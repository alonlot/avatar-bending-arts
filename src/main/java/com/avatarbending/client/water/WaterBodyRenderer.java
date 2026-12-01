package com.avatarbending.client.water;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws a body of water or ice as real 3D geometry - the whole look of a held mass and a thrown
 * glob/shard lives here and in {@link WaterMeshes}, so the VFX engine lane can re-skin it.
 *
 * <ul>
 *   <li><b>Liquid</b> ({@link #liquid}): a subdivided sphere whose vertices wobble with time (a sum of
 *       sines) and stretch along a heading into a teardrop (round head, tapering tail), drawn
 *       translucent with the animated vanilla {@code block/water_still} texture tinted water blue,
 *       lit by the world's packed light. Over it an additive shell carries a fresnel rim (brighter
 *       where the surface turns away from the eye) and a specular glint, so it reads glossy.</li>
 *   <li><b>Ice</b> ({@link #ice}): a faceted crystal mesh, flat-shaded, with the vanilla
 *       {@code block/ice} texture, translucent, plus an additive facet glint.</li>
 *   <li><b>Snow</b> ({@link #snow}): a lumpy packed-snow clump.</li>
 * </ul>
 * All coordinates are world-axis offsets from the entity's render origin (the pose the entity
 * renderer hands over); {@code cam} is the camera in the same space (for the rim and glint).
 */
final class WaterBodyRenderer {
    private static final ResourceLocation WATER_STILL = new ResourceLocation("minecraft", "block/water_still");
    private static final ResourceLocation ICE = new ResourceLocation("minecraft", "block/ice");
    private static final ResourceLocation SNOW = new ResourceLocation("minecraft", "block/snow");
    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "block/white_concrete");
    private static final ResourceLocation GLOW_TEX = new ResourceLocation("avatarbending", "textures/vfx/glow.png");
    /** Texture tiles per block on the liquid surface (2 = the water texture at twice block density). */
    private static final float WATER_TEX_DENSITY = 1.6f;
    private static final float ICE_TEX_DENSITY = 1.2f;
    /** The glint's light: high and a little behind the usual camera. */
    private static final Vec3 LIGHT = new Vec3(0.35, 1.0, 0.3).normalize();

    /** Vanilla's biome-independent water blue (0x3F76E4), a touch brighter so the body reads at a glance. */
    static final float[] WATER_RGB = {0.15f, 0.46f, 1.0f};
    /** The pale sky blue a grazing surface mirrors. */
    static final float[] SKY_RGB = {0.74f, 0.9f, 1.0f};
    static final float[] ICE_RGB = {0.78f, 0.93f, 1.0f};

    /**
     * The shape of a liquid body in its heading frame (along, side, up), unit sphere scaled by
     * these; {@code taper} narrows the tail (a teardrop), {@code wobble} is the surface amplitude
     * (fraction of the radius) and {@code rate} its speed (radians per tick).
     */
    record Shape(float front, float tail, float side, float up, float taper, float wobble, float rate,
                 float ripple) {}

    private WaterBodyRenderer() {}

    // ------------------------------------------------------------------ liquid

    static void liquid(PoseStack pose, MultiBufferSource buffers, int light, Vec3 centre, float radius,
                       Vec3 heading, Shape shape, float time, Vec3 cam, long seed) {
        WaterMeshes.Mesh mesh = WaterMeshes.SPHERE;
        Vec3[] frame = frame(heading);
        int n = mesh.vertexCount();
        float[] pos = new float[n * 3];
        float phase = (seed % 1000) * 0.37f;
        float[] v = mesh.v();
        for (int i = 0; i < n; i++) {
            float px = v[i * 3], py = v[i * 3 + 1], pz = v[i * 3 + 2];
            double w = 1 + shape.wobble() * (0.5 * Math.sin(3.0 * px + 1.7 * py + shape.rate() * time + phase)
                    + 0.3 * Math.sin(2.3 * py - 3.7 * pz + shape.rate() * 1.37 * time + phase * 2)
                    + 0.2 * Math.sin(4.1 * pz + 2.9 * px - shape.rate() * 0.83 * time))
                    // ripples running back along the body
                    + shape.ripple() * Math.sin(7.0 * px + shape.rate() * 3.1 * time + phase);
            double along = px >= 0 ? px * shape.front() : px * shape.tail();
            double narrow = 1 - shape.taper() * Math.max(0, -px);
            double side = py * shape.side() * narrow;
            double up = pz * shape.up() * narrow;
            double r = radius * w;
            pos[i * 3] = (float) (centre.x + r * (frame[0].x * along + frame[1].x * side + frame[2].x * up));
            pos[i * 3 + 1] = (float) (centre.y + r * (frame[0].y * along + frame[1].y * side + frame[2].y * up));
            pos[i * 3 + 2] = (float) (centre.z + r * (frame[0].z * along + frame[1].z * side + frame[2].z * up));
        }
        float[] normals = vertexNormals(pos, mesh.tri());
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite water = sprite(WATER_STILL);
        float flowU = time * 0.012f, flowV = time * 0.02f;

        // Not culled: the far wall of the globe is drawn too (sorted back to front), so the body
        // has depth - denser through the middle, clear at the rim - instead of reading as a bubble.
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        int[] tri = mesh.tri();
        float[] uv = new float[6];
        float[] col = new float[4];
        for (int t = 0; t < tri.length; t += 3) {
            planarUv(pos, tri[t], tri[t + 1], tri[t + 2], WATER_TEX_DENSITY, flowU, flowV, uv);
            for (int k = 0; k < 4; k++) {
                int kk = Math.min(k, 2); // QUADS mode: the triangle's last vertex repeated
                int i = tri[t + kk];
                liquidColor(pos, normals, i, cam, col);
                vertex(body, m, nm, pos, normals, i, col[0], col[1], col[2], col[3],
                        water.getU(uv[kk * 2] * 16), water.getV(uv[kk * 2 + 1] * 16), light);
            }
        }

        // The glossy shell: additive fresnel rim + a tight specular glint, a hair outside the body.
        rimShell(buffers, m, nm, pos, normals, tri, centre, 1.025f, cam, 0.5f, 1.5f, 38f, false);
        // And the window-light highlight painted where the sky would mirror: reads at any distance.
        highlight(buffers, m, nm, centre, radius * Math.max(shape.up(), shape.side()), cam, 1f);
    }

    /**
     * One liquid vertex: the water blue lit by a sun-high light (darker underneath, brighter on top),
     * pulled toward sky-pale at grazing angles (fresnel) and a touch more opaque there.
     */
    private static void liquidColor(float[] pos, float[] normals, int i, Vec3 cam, float[] out) {
        float nx = normals[i * 3], ny = normals[i * 3 + 1], nz = normals[i * 3 + 2];
        float ndl = (float) Math.max(0, nx * LIGHT.x + ny * LIGHT.y + nz * LIGHT.z);
        float fres = fresnel(pos, normals, i, cam);
        float shade = 0.95f + 0.4f * ndl;
        float skyMix = 0.4f * fres + 0.1f * ndl;
        out[0] = Math.min(1f, (WATER_RGB[0] * shade) * (1 - skyMix) + SKY_RGB[0] * skyMix);
        out[1] = Math.min(1f, (WATER_RGB[1] * shade) * (1 - skyMix) + SKY_RGB[1] * skyMix);
        out[2] = Math.min(1f, (WATER_RGB[2] * shade) * (1 - skyMix) + SKY_RGB[2] * skyMix);
        out[3] = Math.min(1f, 0.9f + 0.1f * fres);
    }

    /**
     * A soft white hot-spot and a small hard one on the surface facing the light and the camera, as
     * camera-facing quads: the specular the vertex shell is too coarse to carry at fighting
     * distance. Water is not a light: these are ordinary translucent (alpha-blended, never additive)
     * quads whose alpha is capped at {@link #HIGHLIGHT_MAX_ALPHA}, so the highlight tints the body
     * toward white but cannot exceed it and never reaches the bloom buffer. Only ice glints are additive.
     */
    private static void highlight(MultiBufferSource buffers, Matrix4f m, Matrix3f nm, Vec3 centre, double radius,
                                  Vec3 cam, float strength) {
        Vec3 toCam = cam.subtract(centre);
        double d = toCam.length();
        if (d < 1e-3) return;
        toCam = toCam.scale(1 / d);
        Vec3 n = toCam.scale(0.9).add(LIGHT.scale(0.75)).normalize();
        Vec3 right = toCam.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(toCam).normalize();
        Vec3 at = centre.add(n.scale(radius * 0.93)).add(toCam.scale(0.01));
        VertexConsumer spot = buffers.getBuffer(RenderType.entityTranslucent(GLOW_TEX));
        float cap = HIGHLIGHT_MAX_ALPHA * strength;
        spotQuad(spot, m, nm, at, right, up, (float) radius * 0.55f, 0.45f * cap, toCam);
        spotQuad(spot, m, nm, at.add(right.scale(radius * 0.04)).add(up.scale(radius * 0.03)).add(toCam.scale(0.005)),
                right, up, (float) radius * 0.2f, cap, toCam);
        // A smaller echo on the opposite rim (the ground's bounce light).
        Vec3 echo = centre.add(n.scale(-radius * 0.8)).add(toCam.scale(0.01));
        spotQuad(spot, m, nm, echo, right, up, (float) radius * 0.22f, 0.25f * cap, toCam);
    }

    /** Most opaque a liquid highlight gets: a pale wash over the water, never a white-out. */
    static final float HIGHLIGHT_MAX_ALPHA = 0.5f;

    /** A highlight quad: pale blue-white, alpha-blended (the texture's own alpha is the falloff). */
    private static void spotQuad(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 at, Vec3 right, Vec3 up, float half,
                                 float alpha, Vec3 normal) {
        float[][] c = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] k : c) {
            Vec3 p = at.add(right.scale(k[0] * half)).add(up.scale(k[1] * half));
            vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(0.9f, 0.96f, 1f, Math.min(HIGHLIGHT_MAX_ALPHA, alpha))
                    .uv(k[2], k[3]).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                    .normal(nm, (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nm, Vec3 at, Vec3 right, Vec3 up, float half,
                             float a, Vec3 normal) {
        float[][] c = {{-1, -1, 0, 1}, {1, -1, 1, 1}, {1, 1, 1, 0}, {-1, 1, 0, 0}};
        for (float[] k : c) {
            Vec3 p = at.add(right.scale(k[0] * half)).add(up.scale(k[1] * half));
            vc.vertex(m, (float) p.x, (float) p.y, (float) p.z).color(a, a, a, 1f).uv(k[2], k[3])
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                    .normal(nm, (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
        }
    }

    // ------------------------------------------------------------------ ice and snow

    /**
     * An ice mesh in the heading frame (mesh +X along {@code heading}), scaled by {@code scale},
     * spun about its long axis by {@code spin} radians.
     */
    static void ice(PoseStack pose, MultiBufferSource buffers, int light, Vec3 centre, WaterMeshes.Mesh mesh,
                    float scale, Vec3 heading, float spin, Vec3 cam) {
        float[] pos = place(mesh, centre, scale, heading, spin);
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite ice = sprite(ICE);
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS));
        int[] tri = mesh.tri();
        float[] uv = new float[6];
        float[] fn = new float[3];
        for (int t = 0; t < tri.length; t += 3) {
            faceNormal(pos, tri[t], tri[t + 1], tri[t + 2], fn);
            planarUv(pos, tri[t], tri[t + 1], tri[t + 2], ICE_TEX_DENSITY, 0f, 0f, uv);
            float fres = faceFresnel(pos, tri[t], fn, cam);
            float ndl = Math.max(0f, (float) (fn[0] * LIGHT.x + fn[1] * LIGHT.y + fn[2] * LIGHT.z));
            // Every facet its own value (a hash of its index): the crystal reads cut, not smooth.
            float facet = 0.84f + 0.32f * (((t * 2654435761L) >>> 7 & 255) / 255f);
            float shade = (0.66f + 0.6f * ndl + 0.2f * fres) * facet;
            float alpha = Math.min(1f, 0.88f + 0.12f * fres);
            for (int k = 0; k < 4; k++) {
                int kk = Math.min(k, 2);
                int i = tri[t + kk];
                body.vertex(m, pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color(Math.min(1f, ICE_RGB[0] * shade), Math.min(1f, ICE_RGB[1] * shade),
                                Math.min(1f, ICE_RGB[2] * shade * 1.08f), alpha)
                        .uv(ice.getU(uv[kk * 2] * 16), ice.getV(uv[kk * 2 + 1] * 16))
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(nm, fn[0], fn[1], fn[2]).endVertex();
            }
        }
        rimShell(buffers, m, nm, pos, null, tri, centre, 1.0f, cam, 0.7f, 2.2f, 22f, true);
        glints(buffers, m, nm, pos, centre, scale, cam);
    }

    /**
     * Star glints on the crystal's sharpest corners toward the light (the three best-placed vertices),
     * twinkling out of step: the cold sparkle that makes ice read as ice at a distance (drawn as
     * additive light; water itself gets no such glints).
     */
    private static void glints(MultiBufferSource buffers, Matrix4f m, Matrix3f nm, float[] pos, Vec3 centre,
                               float scale, Vec3 cam) {
        Vec3 toCam = cam.subtract(centre);
        if (toCam.lengthSqr() < 1e-6) return;
        toCam = toCam.normalize();
        Vec3 right = toCam.cross(new Vec3(0, 1, 0));
        right = right.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : right.normalize();
        Vec3 up = right.cross(toCam).normalize();
        Vec3 want = LIGHT.add(toCam).normalize();
        int[] best = {-1, -1, -1};
        double[] score = {-1e9, -1e9, -1e9};
        for (int i = 0; i < pos.length / 3; i++) {
            double sc = (pos[i * 3] - centre.x) * want.x + (pos[i * 3 + 1] - centre.y) * want.y
                    + (pos[i * 3 + 2] - centre.z) * want.z;
            for (int k = 0; k < 3; k++) {
                if (sc > score[k]) {
                    for (int j = 2; j > k; j--) {
                        score[j] = score[j - 1];
                        best[j] = best[j - 1];
                    }
                    score[k] = sc;
                    best[k] = i;
                    break;
                }
            }
        }
        var mc = Minecraft.getInstance();
        double clock = mc.level == null ? 0 : mc.level.getGameTime() + mc.getFrameTime();
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(GLOW_TEX));
        for (int k = 0; k < 3; k++) {
            if (best[k] < 0) continue;
            int i = best[k];
            float tw = (float) (0.55 + 0.45 * Math.sin(clock * 0.45 + k * 2.1 + i));
            Vec3 at = new Vec3(pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2]).add(toCam.scale(0.02));
            float half = Math.max(0.08f, scale * 0.34f) * (0.7f + 0.5f * tw);
            quad(glow, m, nm, at, right, up, half, 0.9f * tw, toCam);
            quad(glow, m, nm, at, right.add(up).normalize(), up.subtract(right).normalize(), half * 1.7f, 0.35f * tw, toCam);
        }
    }

    /** A packed snow clump: a lumpy sphere of the snow texture. */
    static void snow(PoseStack pose, MultiBufferSource buffers, int light, Vec3 centre, float radius, long seed) {
        WaterMeshes.Mesh mesh = WaterMeshes.icosphere(1);
        int n = mesh.vertexCount();
        float[] pos = new float[n * 3];
        float[] v = mesh.v();
        java.util.Random rnd = new java.util.Random(seed);
        for (int i = 0; i < n; i++) {
            float k = radius * (0.82f + 0.3f * rnd.nextFloat());
            pos[i * 3] = (float) centre.x + v[i * 3] * k;
            pos[i * 3 + 1] = (float) centre.y + v[i * 3 + 1] * k;
            pos[i * 3 + 2] = (float) centre.z + v[i * 3 + 2] * k;
        }
        float[] normals = vertexNormals(pos, mesh.tri());
        PoseStack.Pose last = pose.last();
        TextureAtlasSprite snow = sprite(SNOW);
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS));
        int[] tri = mesh.tri();
        float[] uv = new float[6];
        for (int t = 0; t < tri.length; t += 3) {
            planarUv(pos, tri[t], tri[t + 1], tri[t + 2], 2f, 0f, 0f, uv);
            for (int k = 0; k < 4; k++) {
                int kk = Math.min(k, 2);
                vertex(body, last.pose(), last.normal(), pos, normals, tri[t + kk], 0.97f, 0.98f, 1f, 1f,
                        snow.getU(uv[kk * 2] * 16), snow.getV(uv[kk * 2 + 1] * 16), light);
            }
        }
    }

    // ------------------------------------------------------------------ shared

    /**
     * The additive gloss: each vertex's colour is a cool fresnel rim plus a specular glint
     * (half-vector to {@link #LIGHT}), pushed {@code grow} times out from {@code centre}.
     */
    private static void rimShell(MultiBufferSource buffers, Matrix4f m, Matrix3f nm, float[] pos, float[] normals,
                                 int[] tri, Vec3 centre, float grow, Vec3 cam, float rim, float spec, float shine,
                                 boolean flat) {
        TextureAtlasSprite white = sprite(WHITE);
        float u = white.getU(8), vv = white.getV(8);
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
        float[] fn = new float[3];
        for (int t = 0; t < tri.length; t += 3) {
            if (flat) faceNormal(pos, tri[t], tri[t + 1], tri[t + 2], fn);
            for (int k = 0; k < 4; k++) {
                int i = tri[t + Math.min(k, 2)];
                float nx, ny, nz;
                if (flat) {
                    nx = fn[0];
                    ny = fn[1];
                    nz = fn[2];
                } else {
                    nx = normals[i * 3];
                    ny = normals[i * 3 + 1];
                    nz = normals[i * 3 + 2];
                }
                double vx = cam.x - pos[i * 3], vy = cam.y - pos[i * 3 + 1], vz = cam.z - pos[i * 3 + 2];
                double vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
                if (vl < 1e-6) vl = 1;
                vx /= vl;
                vy /= vl;
                vz /= vl;
                double ndv = nx * vx + ny * vy + nz * vz;
                double f = Math.pow(1 - Math.min(1, Math.abs(ndv)), 2.2);
                double hx = vx + LIGHT.x, hy = vy + LIGHT.y, hz = vz + LIGHT.z;
                double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
                double ndh = hl < 1e-6 ? 0 : (nx * hx + ny * hy + nz * hz) / hl;
                double s = ndv > 0 ? Math.pow(Math.max(0, ndh), shine) : 0;
                float c = (float) (rim * f);
                float g = (float) (spec * s);
                float x = (float) (centre.x + (pos[i * 3] - centre.x) * grow);
                float y = (float) (centre.y + (pos[i * 3 + 1] - centre.y) * grow);
                float z = (float) (centre.z + (pos[i * 3 + 2] - centre.z) * grow);
                glow.vertex(m, x, y, z)
                        .color(Math.min(1f, 0.3f * c + g), Math.min(1f, 0.62f * c + g), Math.min(1f, c + g), 1f)
                        .uv(u, vv).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                        .normal(nm, nx, ny, nz).endVertex();
            }
        }
    }

    /** Mesh vertices placed in the heading frame: x along, y side, z up; spun about x. */
    static float[] place(WaterMeshes.Mesh mesh, Vec3 centre, float scale, Vec3 heading, float spin) {
        Vec3[] f = frame(heading);
        double cs = Math.cos(spin), sn = Math.sin(spin);
        float[] v = mesh.v();
        float[] pos = new float[v.length];
        for (int i = 0; i < mesh.vertexCount(); i++) {
            double a = v[i * 3] * scale;
            double y0 = v[i * 3 + 1] * scale, z0 = v[i * 3 + 2] * scale;
            double s = y0 * cs - z0 * sn, u = y0 * sn + z0 * cs;
            pos[i * 3] = (float) (centre.x + f[0].x * a + f[1].x * s + f[2].x * u);
            pos[i * 3 + 1] = (float) (centre.y + f[0].y * a + f[1].y * s + f[2].y * u);
            pos[i * 3 + 2] = (float) (centre.z + f[0].z * a + f[1].z * s + f[2].z * u);
        }
        return pos;
    }

    /** {along, side, up} for a heading (a vertical heading takes +X as its side). */
    static Vec3[] frame(Vec3 heading) {
        Vec3 d = heading == null || heading.lengthSqr() < 1e-10 ? new Vec3(0, 0, 1) : heading.normalize();
        Vec3 side = d.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1e-6 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(d).normalize();
        return new Vec3[] {d, side, up};
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f nm, float[] pos, float[] normals, int i,
                               float r, float g, float b, float a, float u, float v, int light) {
        vc.vertex(m, pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                .color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                .normal(nm, normals[i * 3], normals[i * 3 + 1], normals[i * 3 + 2]).endVertex();
    }

    private static float[] vertexNormals(float[] pos, int[] tri) {
        float[] nrm = new float[pos.length];
        float[] fn = new float[3];
        for (int t = 0; t < tri.length; t += 3) {
            faceNormalRaw(pos, tri[t], tri[t + 1], tri[t + 2], fn); // area-weighted
            for (int k = 0; k < 3; k++) {
                int i = tri[t + k] * 3;
                nrm[i] += fn[0];
                nrm[i + 1] += fn[1];
                nrm[i + 2] += fn[2];
            }
        }
        for (int i = 0; i < nrm.length; i += 3) {
            float l = (float) Math.sqrt(nrm[i] * nrm[i] + nrm[i + 1] * nrm[i + 1] + nrm[i + 2] * nrm[i + 2]);
            if (l > 1e-9f) {
                nrm[i] /= l;
                nrm[i + 1] /= l;
                nrm[i + 2] /= l;
            } else {
                nrm[i + 1] = 1;
            }
        }
        return nrm;
    }

    private static void faceNormalRaw(float[] p, int a, int b, int c, float[] out) {
        a *= 3;
        b *= 3;
        c *= 3;
        float ux = p[b] - p[a], uy = p[b + 1] - p[a + 1], uz = p[b + 2] - p[a + 2];
        float wx = p[c] - p[a], wy = p[c + 1] - p[a + 1], wz = p[c + 2] - p[a + 2];
        out[0] = uy * wz - uz * wy;
        out[1] = uz * wx - ux * wz;
        out[2] = ux * wy - uy * wx;
    }

    private static void faceNormal(float[] p, int a, int b, int c, float[] out) {
        faceNormalRaw(p, a, b, c, out);
        float l = (float) Math.sqrt(out[0] * out[0] + out[1] * out[1] + out[2] * out[2]);
        if (l < 1e-9f) {
            out[0] = 0;
            out[1] = 1;
            out[2] = 0;
            return;
        }
        out[0] /= l;
        out[1] /= l;
        out[2] /= l;
    }

    private static float fresnel(float[] pos, float[] normals, int i, Vec3 cam) {
        double vx = cam.x - pos[i * 3], vy = cam.y - pos[i * 3 + 1], vz = cam.z - pos[i * 3 + 2];
        double l = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (l < 1e-6) return 0f;
        double d = (normals[i * 3] * vx + normals[i * 3 + 1] * vy + normals[i * 3 + 2] * vz) / l;
        return (float) Math.pow(1 - Math.min(1, Math.abs(d)), 2);
    }

    private static float faceFresnel(float[] pos, int i, float[] fn, Vec3 cam) {
        double vx = cam.x - pos[i * 3], vy = cam.y - pos[i * 3 + 1], vz = cam.z - pos[i * 3 + 2];
        double l = Math.sqrt(vx * vx + vy * vy + vz * vz);
        if (l < 1e-6) return 0f;
        double d = (fn[0] * vx + fn[1] * vy + fn[2] * vz) / l;
        return (float) Math.pow(1 - Math.min(1, Math.abs(d)), 2);
    }

    /**
     * Texture coordinates (0..1 of the sprite) for one triangle: planar projection on the face's
     * dominant axis at {@code density} tiles per block, shifted so the triangle sits inside one
     * tile (neighbours mostly share the same tile, so the texture runs across faces).
     */
    private static void planarUv(float[] p, int a, int b, int c, float density, float du, float dv, float[] out) {
        float[] n = new float[3];
        faceNormalRaw(p, a, b, c, n);
        float ax = Math.abs(n[0]), ay = Math.abs(n[1]), az = Math.abs(n[2]);
        int[] idx = {a * 3, b * 3, c * 3};
        float minU = Float.MAX_VALUE, minV = Float.MAX_VALUE, maxU = -Float.MAX_VALUE, maxV = -Float.MAX_VALUE;
        for (int k = 0; k < 3; k++) {
            int i = idx[k];
            float u, v;
            if (ay >= ax && ay >= az) {
                u = p[i];
                v = p[i + 2];
            } else if (ax >= az) {
                u = p[i + 2];
                v = -p[i + 1];
            } else {
                u = p[i];
                v = -p[i + 1];
            }
            u = u * density + du;
            v = v * density + dv;
            out[k * 2] = u;
            out[k * 2 + 1] = v;
            minU = Math.min(minU, u);
            minV = Math.min(minV, v);
            maxU = Math.max(maxU, u);
            maxV = Math.max(maxV, v);
        }
        float shiftU = (float) Math.floor(minU), shiftV = (float) Math.floor(minV);
        if (maxU - shiftU > 1f) shiftU = maxU - 1f;
        if (maxV - shiftV > 1f) shiftV = maxV - 1f;
        float spanU = maxU - minU, spanV = maxV - minV;
        for (int k = 0; k < 3; k++) {
            float u = out[k * 2] - shiftU, v = out[k * 2 + 1] - shiftV;
            if (spanU > 1f) u = (out[k * 2] - minU) / spanU;
            if (spanV > 1f) v = (out[k * 2 + 1] - minV) / spanV;
            out[k * 2] = Math.max(0f, Math.min(1f, u));
            out[k * 2 + 1] = Math.max(0f, Math.min(1f, v));
        }
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }
}
