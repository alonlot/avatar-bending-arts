package com.avatarbending.client.water;

import com.avatarbending.core.water.SpiritTendrilRules;
import com.avatarbending.core.water.SpoutColumnLook;
import com.avatarbending.core.water.WaterSnareRules;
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
    private static final ResourceLocation FOAM = new ResourceLocation("minecraft", "block/white_wool");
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
        drawLiquid(pose, buffers, light, pos, mesh.tri(), centre, time, cam, 0.9f, true);
        // The window-light highlight painted where the sky would mirror: reads at any distance.
        PoseStack.Pose last = pose.last();
        highlight(buffers, last.pose(), last.normal(), centre, radius * Math.max(shape.up(), shape.side()), cam, 1f);
    }

    /**
     * The shared liquid look: translucent animated water texture on {@code tri} over {@code pos}
     * (both faces, so the body has depth) with the additive gloss shell on top; {@code baseAlpha}
     * is the opacity of a face seen head-on (0.9 for the held mass, lower for a column you can see into).
     */
    private static void drawLiquid(PoseStack pose, MultiBufferSource buffers, int light, float[] pos, int[] tri,
                                   Vec3 centre, float time, Vec3 cam, float baseAlpha, boolean glossy) {
        float[] normals = vertexNormals(pos, tri);
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite water = sprite(WATER_STILL);
        float flowU = time * 0.012f, flowV = time * 0.02f;

        // Not culled: the far wall of the globe is drawn too (sorted back to front), so the body
        // has depth - denser through the middle, clear at the rim - instead of reading as a bubble.
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        float[] uv = new float[6];
        float[] col = new float[4];
        for (int t = 0; t < tri.length; t += 3) {
            planarUv(pos, tri[t], tri[t + 1], tri[t + 2], WATER_TEX_DENSITY, flowU, flowV, uv);
            for (int k = 0; k < 4; k++) {
                int kk = Math.min(k, 2); // QUADS mode: the triangle's last vertex repeated
                int i = tri[t + kk];
                liquidColor(pos, normals, i, cam, baseAlpha, col);
                vertex(body, m, nm, pos, normals, i, col[0], col[1], col[2], col[3],
                        water.getU(uv[kk * 2] * 16), water.getV(uv[kk * 2 + 1] * 16), light);
            }
        }

        // The glossy shell: additive fresnel rim + specular glint, a hair outside the body. The held
        // mass gets the tight, bright glint; the thinner bodies a gentler one.
        if (glossy) {
            rimShell(buffers, m, nm, pos, normals, tri, centre, 1.025f, cam, 0.5f, 1.5f, 38f, false);
        } else {
            rimShell(buffers, m, nm, pos, normals, tri, centre, 1.025f, cam, 0.45f * rimGain, 0.75f * rimGain, 10f, false);
        }
    }

    /**
     * One liquid vertex: the water blue lit by a sun-high light (darker underneath, brighter on top),
     * pulled toward sky-pale at grazing angles (fresnel) and more opaque there: {@code baseAlpha}
     * head-on, rising to fully opaque at the rim.
     */
    /** Liquid colour (0..1 rgb) the next held mass is drawn in instead of plain water; set only around one draw call. */
    static float[] liquidTint;
    /** Minimum alpha of a tinted body (0.93 for a held mass; lower for a translucent column). */
    static float tintAlpha = 0.93f;
    /** Scales the soft gloss rim of non-glossy bodies. */
    static float rimGain = 1f;

    private static void liquidColor(float[] pos, float[] normals, int i, Vec3 cam, float baseAlpha,
                                    float[] out) {
        float nx = normals[i * 3], ny = normals[i * 3 + 1], nz = normals[i * 3 + 2];
        float ndl = (float) Math.max(0, nx * LIGHT.x + ny * LIGHT.y + nz * LIGHT.z);
        float fres = fresnel(pos, normals, i, cam);
        float shade = 0.95f + 0.4f * ndl;
        float skyMix = 0.4f * fres + 0.1f * ndl;
        out[0] = Math.min(1f, (WATER_RGB[0] * shade) * (1 - skyMix) + SKY_RGB[0] * skyMix);
        out[1] = Math.min(1f, (WATER_RGB[1] * shade) * (1 - skyMix) + SKY_RGB[1] * skyMix);
        out[2] = Math.min(1f, (WATER_RGB[2] * shade) * (1 - skyMix) + SKY_RGB[2] * skyMix);
        out[3] = Math.min(1f, baseAlpha + (1f - baseAlpha) * fres);
        if (liquidTint != null) {
            float[] t = liquidTint;
            for (int c = 0; c < 3; c++) out[c] = Math.min(1f, (t[c] * shade) * (1 - 0.6f * skyMix));
            out[3] = Math.max(out[3], tintAlpha);
        }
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
        drawIce(pose, buffers, light, place(mesh, centre, scale, heading, spin), mesh.tri(), centre, scale, cam, 1f,
                ICE_RGB, 0f);
    }

    /** {@link #ice} in a steel-blue tint and a fixed translucency ({@code alpha}): the swarm's small daggers. */
    static void iceTinted(PoseStack pose, MultiBufferSource buffers, int light, Vec3 centre, WaterMeshes.Mesh mesh,
                          float scale, Vec3 heading, float spin, Vec3 cam, float[] rgb, float alpha) {
        drawIce(pose, buffers, light, place(mesh, centre, scale, heading, spin), mesh.tri(), centre, scale, cam, 1f,
                rgb, alpha);
    }

    /** {@link #ice}, brighter and fully opaque ({@code boost} above 1): a white-cyan core with bright edges. */
    static void iceBright(PoseStack pose, MultiBufferSource buffers, int light, Vec3 centre, WaterMeshes.Mesh mesh,
                          float scale, Vec3 heading, float spin, Vec3 cam, float boost) {
        drawIce(pose, buffers, light, place(mesh, centre, scale, heading, spin), mesh.tri(), centre, scale, cam, boost,
                ICE_RGB, 0f);
    }

    /** The shared ice look: flat-shaded translucent ice facets with an additive facet glint. */
    private static void drawIce(PoseStack pose, MultiBufferSource buffers, int light, float[] pos, int[] tri,
                                Vec3 centre, float scale, Vec3 cam, float boost, float[] rgb, float alphaFixed) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite ice = sprite(ICE);
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS));
        float[] uv = new float[6];
        float[] fn = new float[3];
        for (int t = 0; t < tri.length; t += 3) {
            faceNormal(pos, tri[t], tri[t + 1], tri[t + 2], fn);
            planarUv(pos, tri[t], tri[t + 1], tri[t + 2], ICE_TEX_DENSITY, 0f, 0f, uv);
            float fres = faceFresnel(pos, tri[t], fn, cam);
            float ndl = Math.max(0f, (float) (fn[0] * LIGHT.x + fn[1] * LIGHT.y + fn[2] * LIGHT.z));
            // Every facet its own value (a hash of its index): the crystal reads cut, not smooth.
            float facet = 0.84f + 0.32f * (((t * 2654435761L) >>> 7 & 255) / 255f);
            float shade = (0.66f + 0.6f * ndl + 0.2f * fres) * facet * boost;
            float alpha = alphaFixed > 0f ? alphaFixed : boost > 1f ? 1f : Math.min(1f, 0.88f + 0.12f * fres);
            for (int k = 0; k < 4; k++) {
                int kk = Math.min(k, 2);
                int i = tri[t + kk];
                body.vertex(m, pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color(Math.min(1f, rgb[0] * shade), Math.min(1f, rgb[1] * shade),
                                Math.min(1f, rgb[2] * shade * 1.08f), alpha)
                        .uv(ice.getU(uv[kk * 2] * 16), ice.getV(uv[kk * 2 + 1] * 16))
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(nm, fn[0], fn[1], fn[2]).endVertex();
            }
        }
        rimShell(buffers, m, nm, pos, null, tri, centre, 1.0f, cam, 0.7f * boost, 2.2f, 22f, true);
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

    // ------------------------------------------------------------------ spout, maelstrom, rings, rain

    private static final java.util.Map<Long, int[]> GRIDS = new java.util.HashMap<>();

    /**
     * Triangles over a {@code rows x cols} vertex grid (vertex = row * cols + col), wrapping round
     * the columns (a tube's rim) and, with {@code wrapRows}, round the rows too (a ring). {@code both}
     * adds the reverse winding so a culled (ice) pass shows either side.
     */
    static int[] grid(int rows, int cols, boolean wrapRows, boolean both) {
        return grid(rows, cols, wrapRows, both, false);
    }

    /** As {@link #grid(int, int, boolean, boolean)}; {@code flip} reverses the winding (normals face the other way). */
    static int[] grid(int rows, int cols, boolean wrapRows, boolean both, boolean flip) {
        long key = ((long) rows << 40) | ((long) cols << 8) | (wrapRows ? 2 : 0) | (both ? 1 : 0) | (flip ? 4 : 0);
        return GRIDS.computeIfAbsent(key, k -> {
            int rr = wrapRows ? rows : rows - 1;
            int[] t = new int[rr * cols * 6 * (both ? 2 : 1)];
            int n = 0;
            for (int r = 0; r < rr; r++) {
                int r1 = (r + 1) % rows;
                for (int c = 0; c < cols; c++) {
                    int c1 = (c + 1) % cols;
                    int a = r * cols + c, b = r * cols + c1, d = r1 * cols + c, e = r1 * cols + c1;
                    if (flip) {
                        t[n++] = a; t[n++] = e; t[n++] = b;
                        t[n++] = a; t[n++] = d; t[n++] = e;
                    } else {
                        t[n++] = a; t[n++] = b; t[n++] = e;
                        t[n++] = a; t[n++] = e; t[n++] = d;
                    }
                    if (both) {
                        t[n++] = a; t[n++] = e; t[n++] = b;
                        t[n++] = a; t[n++] = d; t[n++] = e;
                    }
                }
            }
            return t;
        });
    }

    /**
     * The spout: a solid, pale column of twisting, fluted water ({@link SpoutColumnLook}: ~1.1 thick, body #74bac6 to
     * #8ed4dd, highlights toward #d3e9eb, shade #2d6874) from the base (the render origin) up {@code height} blocks, its
     * axis wandering in a slow coil, with three thin white streaks spiralling up it (on up round the bender's lower
     * body, {@code height} + 1) and a flat splash ring on the surface at its foot.
     */
    static void column(PoseStack pose, MultiBufferSource buffers, int light, float height, float time, Vec3 cam,
                       long seed) {
        float h = Math.max(0.6f, height);
        float phase = (seed % 1000) * 0.37f;
        int rows = Math.max(8, Math.min(64, Math.round(h * 5f) + 2));
        int cols = 20;
        float[] pos = new float[rows * cols * 3];
        for (int i = 0; i < rows; i++) {
            double f = (double) i / (rows - 1);
            double wander = 0.10 * (1 - 0.6 * f);
            double cx = wander * Math.cos(time * 0.22 + phase - f * 4.5);
            double cz = wander * Math.sin(time * 0.22 + phase - f * 4.5);
            double radius = SpoutColumnLook.radiusAt(f) * (1 + 0.04 * Math.sin(f * 16 - time * 0.7));
            for (int j = 0; j < cols; j++) {
                double a = 2 * Math.PI * j / cols;
                double r = radius * (1 + 0.10 * Math.cos(3 * a - f * 6.5 + time * 0.30 + phase));
                int o = (i * cols + j) * 3;
                pos[o] = (float) (cx + r * Math.cos(a));
                pos[o + 1] = (float) (f * h);
                pos[o + 2] = (float) (cz + r * Math.sin(a));
            }
        }
        drawPaleColumn(pose, buffers, light, pos, grid(rows, cols, false, false), cam);

        // Three thin white streaks spiralling up the column and round the bender's legs.
        double total = h + 1.0;
        int steps = Math.max(16, Math.min(110, (int) Math.round(total * 8)));
        double turns = Math.max(1.5, total / SpoutColumnLook.BLOCKS_PER_TURN);
        for (int k = 0; k < SpoutColumnLook.STREAK_COUNT; k++) {
            double[][] c = new double[steps][3];
            double[] radii = new double[steps];
            for (int i = 0; i < steps; i++) {
                double f = (double) i / (steps - 1);
                double y = f * total;
                double a = time * 0.3 + phase + f * turns * 2 * Math.PI + k * 2 * Math.PI / SpoutColumnLook.STREAK_COUNT;
                double rr = SpoutColumnLook.radiusAt(Math.min(1.0, y / h)) * 1.06 + 0.03;
                c[i][0] = rr * Math.cos(a);
                c[i][1] = y;
                c[i][2] = rr * Math.sin(a);
                radii[i] = SpoutColumnLook.STREAK_WIDTH * 0.5 * Math.min(1.0, Math.min(f * 12, (1 - f) * 12) + 0.25);
            }
            drawFlatColour(pose, buffers, light, tube(c, radii, 6), grid(steps, 6, false, false), SpoutColumnLook.STREAK_RGB, 0.95f);
        }

        // The splash ring: a flat band of pale foam on the surface, breathing a little.
        int ringCols = 32;
        float[] ring = new float[2 * ringCols * 3];
        double outer = SpoutColumnLook.SPLASH_RING_RADIUS * (1 + 0.03 * Math.sin(time * 0.5 + phase));
        double inner = outer - SpoutColumnLook.SPLASH_RING_BAND;
        for (int j = 0; j < ringCols; j++) {
            double a = 2 * Math.PI * j / ringCols;
            double wob = 1 + 0.06 * Math.sin(5 * a + time * 0.4 + phase);
            for (int rI = 0; rI < 2; rI++) {
                double rad = (rI == 0 ? inner : outer) * wob;
                int o = (rI * ringCols + j) * 3;
                ring[o] = (float) (rad * Math.cos(a));
                ring[o + 1] = 0.05f;
                ring[o + 2] = (float) (rad * Math.sin(a));
            }
        }
        drawFlatColour(pose, buffers, light, ring, grid(2, ringCols, false, false), SpoutColumnLook.STREAK_RGB, 0.8f);
    }

    /** The spout body: solid, lit per vertex from the shade colour through the body to the highlight (see {@link SpoutColumnLook#colourAt}). */
    private static void drawPaleColumn(PoseStack pose, MultiBufferSource buffers, int light, float[] pos, int[] tri, Vec3 cam) {
        float[] normals = vertexNormals(pos, tri);
        PoseStack.Pose last = pose.last();
        TextureAtlasSprite white = sprite(WHITE);
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        Vec3 sun = new Vec3(0.55, 0.35, 0.45).normalize();
        float u = white.getU(8), v = white.getV(8);
        int lit = Math.max(light, 0xB000B0);
        for (int t = 0; t < tri.length; t += 3) {
            for (int k = 0; k < 4; k++) {
                int i = tri[t + Math.min(k, 2)];
                float nx = normals[i * 3], ny = normals[i * 3 + 1], nz = normals[i * 3 + 2];
                double l = 0.5 + 0.5 * (nx * sun.x + ny * sun.y + nz * sun.z);
                float fres = fresnel(pos, normals, i, cam);
                l = Math.min(1.0, l * 0.82 + 0.28 * fres + 0.08);
                int rgb = SpoutColumnLook.colourAt(l);
                body.vertex(last.pose(), pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, SpoutColumnLook.BODY_ALPHA)
                        .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lit)
                        .normal(last.normal(), nx, ny, nz).endVertex();
            }
        }
    }

    /** A flat-coloured translucent surface (streaks, rings): {@code rgb} as 0xRRGGBB at {@code alpha}, unlit. */
    private static void drawFlatColour(PoseStack pose, MultiBufferSource buffers, int light, float[] pos, int[] tri, int rgb,
                                       float alpha) {
        float[] normals = vertexNormals(pos, tri);
        PoseStack.Pose last = pose.last();
        TextureAtlasSprite white = sprite(WHITE);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        float u = white.getU(8), v = white.getV(8);
        int lit = Math.max(light, 0xD000D0);
        for (int t = 0; t < tri.length; t += 3) {
            for (int k = 0; k < 4; k++) {
                int i = tri[t + Math.min(k, 2)];
                vc.vertex(last.pose(), pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, alpha)
                        .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lit)
                        .normal(last.normal(), normals[i * 3], normals[i * 3 + 1], normals[i * 3 + 2]).endVertex();
            }
        }
    }

    /**
     * The maelstrom: a SUNKEN whirlpool funnel (the render origin sits in the block it turns on). The rim is level
     * with the water and the wall dips {@link com.avatarbending.core.water.SpoutMath#FUNNEL_DEPTH} blocks to the
     * eye, twisting faster toward it; a darker core fills the eye and four white foam ribbons wind inward along
     * the wall. {@code radius} is the rim's reach.
     */
    static void funnel(PoseStack pose, MultiBufferSource buffers, int light, float radius, float time, Vec3 cam,
                       long seed) {
        float phase = (seed % 1000) * 0.37f;
        int rows = 14, cols = 32;
        Vec3 mid = new Vec3(0, com.avatarbending.core.water.SpoutMath.FUNNEL_RIM_Y - 0.3, 0);
        drawFunnelWall(pose, buffers, light, radius, time, cam, phase, rows, cols, 0.0, 1.0, 0.55f);
        // The dark core: the inner half of the wall again, tinted deep blue and nearly opaque.
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        liquidTint = new float[] {0.03f, 0.09f, 0.20f};
        tintAlpha = 0.9f;
        try {
            drawFunnelWall(pose, buffers, light, radius, time, cam, phase, 8, cols, 0.55, 1.0, 0.9f);
            // White foam ribbons turning inward along the wall.
            liquidTint = new float[] {0.97f, 0.99f, 1f};
            tintAlpha = 0.92f;
            int armsN = com.avatarbending.core.water.SpoutMath.FUNNEL_FOAM_ARMS;
            for (int k = 0; k < armsN; k++) {
                int steps = 44;
                double[][] c = new double[steps][3];
                double[] radii = new double[steps];
                for (int i = 0; i < steps; i++) {
                    double f = (double) i / (steps - 1);
                    double a = time * (0.28 + 0.55 * f) + phase + f * 2.3 * Math.PI + k * 2 * Math.PI / armsN;
                    double rr = radius * 0.8 * Math.pow(1 - f, 1.5) + 0.35;
                    c[i][0] = rr * Math.cos(a);
                    c[i][1] = com.avatarbending.core.water.SpoutMath.funnelY(f) + 0.06;
                    c[i][2] = rr * Math.sin(a);
                    radii[i] = 0.13 * Math.min(1.0, Math.min(f * 6 + 0.3, (1 - f) * 6)) + 0.03;
                }
                drawFoam(pose, buffers, light, tube(c, radii, 6), grid(steps, 6, false, false));
            }
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
        }
    }

    /** The tornado's three liquids: body #639eb8, highlight #a6d3e1, foam #d9f6fc. */
    private static final float[] TORNADO_BODY = rgb(0x63, 0x9e, 0xb8);
    private static final float[] TORNADO_HIGHLIGHT = rgb(0xa6, 0xd3, 0xe1);
    private static final float[] TORNADO_FOAM = rgb(0xd9, 0xf6, 0xfc);

    private static float[] rgb(int r, int g, int b) { return new float[] {r / 255f, g / 255f, b / 255f}; }

    /**
     * The Avatar State's tornado: an UPRIGHT funnel standing on the render origin,
     * {@link com.avatarbending.core.water.SpoutMath#TORNADO_HEIGHT} tall, opening from
     * {@link com.avatarbending.core.water.SpoutMath#TORNADO_BASE_RADIUS} at the foot to
     * {@link com.avatarbending.core.water.SpoutMath#TORNADO_TOP_RADIUS} at the crown, twisting as it climbs. A paler band
     * of the wall and three foam ribbons spiral up its skin.
     */
    static void tornado(PoseStack pose, MultiBufferSource buffers, int light, float time, Vec3 cam, long seed) {
        double h = com.avatarbending.core.water.SpoutMath.TORNADO_HEIGHT;
        float phase = (seed % 1000) * 0.37f;
        int rows = 22, cols = 28;
        Vec3 mid = new Vec3(0, h * 0.5, 0);
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            liquidTint = TORNADO_BODY;
            tintAlpha = 0.55f;
            rimGain = 0.5f;
            drawTornadoWall(pose, buffers, light, time, cam, phase, rows, cols, 0.0, 1.0, 1.0, mid, 0.62f);
            liquidTint = TORNADO_HIGHLIGHT; // an inner, brighter skin over the lower two thirds
            tintAlpha = 0.5f;
            drawTornadoWall(pose, buffers, light, time * 1.3f, cam, phase + 1.7f, 14, cols, 0.0, 0.7, 0.8, mid, 0.5f);
            liquidTint = TORNADO_FOAM;
            tintAlpha = 0.9f;
            for (int k = 0; k < 3; k++) {
                int steps = 40;
                double[][] c = new double[steps][3];
                double[] radii = new double[steps];
                for (int i = 0; i < steps; i++) {
                    double f = (double) i / (steps - 1);
                    double a = time * 0.55 + phase + f * 3.2 * Math.PI + k * 2 * Math.PI / 3;
                    double r = com.avatarbending.core.water.SpoutMath.tornadoRadius(f) * 1.04 + 0.03;
                    c[i][0] = r * Math.cos(a);
                    c[i][1] = f * h;
                    c[i][2] = r * Math.sin(a);
                    radii[i] = 0.10 * Math.min(1.0, Math.min(f * 8 + 0.3, (1 - f) * 8)) + 0.03;
                }
                drawLiquid(pose, buffers, light, tube(c, radii, 5), grid(steps, 5, false, false), mid, time, cam, 0.9f, false);
            }
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
        }
    }

    private static void drawTornadoWall(PoseStack pose, MultiBufferSource buffers, int light, float time, Vec3 cam,
                                        float phase, int rows, int cols, double f0, double f1, double girth, Vec3 mid,
                                        float alpha) {
        double h = com.avatarbending.core.water.SpoutMath.TORNADO_HEIGHT;
        float[] pos = new float[rows * cols * 3];
        for (int i = 0; i < rows; i++) {
            double f = f0 + (f1 - f0) * i / (rows - 1);
            double base = com.avatarbending.core.water.SpoutMath.tornadoRadius(f) * girth;
            double sway = 0.12 * f * Math.sin(time * 0.2 + phase + f * 5.0);
            for (int j = 0; j < cols; j++) {
                double a = 2 * Math.PI * j / cols + time * (0.5 - 0.18 * f) + f * 4.0 + phase;
                double r = base * (1 + 0.08 * Math.sin(4 * a - time * 0.35 + f * 6.0));
                int o = (i * cols + j) * 3;
                pos[o] = (float) (r * Math.cos(a) + sway);
                pos[o + 1] = (float) (f * h);
                pos[o + 2] = (float) (r * Math.sin(a));
            }
        }
        drawLiquid(pose, buffers, light, pos, grid(rows, cols, false, false), mid, time, cam, alpha, false);
    }

    /** A white foam body (the snow texture, near opaque), for the whirlpool's spiral ribbons. */
    private static void drawFoam(PoseStack pose, MultiBufferSource buffers, int light, float[] pos, int[] tri) {
        float[] normals = vertexNormals(pos, tri);
        PoseStack.Pose last = pose.last();
        TextureAtlasSprite snow = sprite(FOAM);
        VertexConsumer body = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
        float[] uv = new float[6];
        for (int t = 0; t < tri.length; t += 3) {
            planarUv(pos, tri[t], tri[t + 1], tri[t + 2], 2f, 0f, 0f, uv);
            for (int k = 0; k < 4; k++) {
                int kk = Math.min(k, 2);
                vertex(body, last.pose(), last.normal(), pos, normals, tri[t + kk], 1f, 1f, 1f, 0.95f,
                        snow.getU(uv[kk * 2] * 16), snow.getV(uv[kk * 2 + 1] * 16), Math.max(light, 0xB000B0));
            }
        }
    }

    /** The funnel wall between depth fractions {@code f0}..{@code f1} (0 = rim, 1 = eye). */
    private static void drawFunnelWall(PoseStack pose, MultiBufferSource buffers, int light, float radius, float time,
                                       Vec3 cam, float phase, int rows, int cols, double f0, double f1, float alpha) {
        float[] pos = new float[rows * cols * 3];
        for (int i = 0; i < rows; i++) {
            double f = f0 + (f1 - f0) * i / (rows - 1);
            double base = radius * Math.pow(1 - f, 1.5) + 0.3;
            double y = com.avatarbending.core.water.SpoutMath.funnelY(f);
            for (int j = 0; j < cols; j++) {
                double a = 2 * Math.PI * j / cols + time * (0.16 + 0.55 * f) + f * 5.0 + phase;
                double r = base * (1 + 0.06 * Math.sin(5 * a - time * 0.3));
                int o = (i * cols + j) * 3;
                pos[o] = (float) (r * Math.cos(a));
                pos[o + 1] = (float) (y + 0.05 * Math.sin(3 * a + time * 0.4) * (1 - f));
                pos[o + 2] = (float) (r * Math.sin(a));
            }
        }
        drawLiquid(pose, buffers, light, pos, grid(rows, cols, false, false), new Vec3(0, 0.1, 0), time, cam, alpha, false);
    }

    /**
     * The drill: a spinning, fluted, pointed bit of water of the given {@code length} along
     * {@code axis} from the render origin (the hands), widest two thirds of the way out, with two
     * strands wound tight round it. {@code grow} (0..1) is how far it has extended (and, at the
     * end, withdrawn).
     */
    static void drill(PoseStack pose, MultiBufferSource buffers, int light, Vec3 axis, float length, float grow,
                      float time, Vec3 cam, long seed) {
        float len = Math.max(0.3f, length * Math.max(0.05f, Math.min(1f, grow)));
        Vec3[] f = frame(axis); // {along, side, up}
        float phase = (seed % 1000) * 0.37f;
        int rows = Math.max(8, Math.min(40, Math.round(len * 5f) + 2));
        int cols = 14;
        float[] pos = new float[rows * cols * 3];
        double maxR = 0.52;
        for (int i = 0; i < rows; i++) {
            double t = (double) i / (rows - 1);
            double r = maxR * Math.sin(Math.PI * Math.pow(t, 0.75)) + 0.03;
            for (int j = 0; j < cols; j++) {
                double a = 2 * Math.PI * j / cols;
                double rr = r * (1 + 0.28 * Math.cos(3 * a - t * 9 + time * 1.1 + phase));
                double sd = Math.cos(a) * rr, up = Math.sin(a) * rr;
                int o = (i * cols + j) * 3;
                pos[o] = (float) (f[0].x * t * len + f[1].x * sd + f[2].x * up);
                pos[o + 1] = (float) (f[0].y * t * len + f[1].y * sd + f[2].y * up);
                pos[o + 2] = (float) (f[0].z * t * len + f[1].z * sd + f[2].z * up);
            }
        }
        Vec3 mid = f[0].scale(len * 0.5);
        drawLiquid(pose, buffers, light, pos, grid(rows, cols, false, false), mid, time, cam, 0.62f, false);
        for (int k = 0; k < 2; k++) {
            int steps = Math.max(16, Math.round(len * 9f));
            double[][] c = new double[steps][3];
            double[] radii = new double[steps];
            for (int i = 0; i < steps; i++) {
                double t = (double) i / (steps - 1);
                double r = maxR * Math.sin(Math.PI * Math.pow(t, 0.75)) * 1.12 + 0.05;
                double a = time * 1.3 + phase + t * len * 2.6 + k * Math.PI;
                double sd = Math.cos(a) * r, up = Math.sin(a) * r;
                c[i][0] = f[0].x * t * len + f[1].x * sd + f[2].x * up;
                c[i][1] = f[0].y * t * len + f[1].y * sd + f[2].y * up;
                c[i][2] = f[0].z * t * len + f[1].z * sd + f[2].z * up;
                radii[i] = 0.07 * Math.min(1.0, Math.min(t * 8, (1 - t) * 8)) + 0.01;
            }
            drawLiquid(pose, buffers, light, tube(c, radii, 6), grid(steps, 6, false, false), mid, time, cam, 0.85f, false);
        }
    }

    /**
     * The torrent: a translucent, twisting column of mid-blue water from {@code tail} (render-origin
     * relative, the hands) to the head at the origin, {@code width} blocks thick at its fullest. It
     * starts about 0.5 block across at the hands, widens over the first three blocks and ends in a
     * rounded head. Pale foam streaks (short broken segments, not ropes) run along its surface.
     * {@code drain} 0..1 withdraws the hand end toward the head (the column draining away).
     */
    static void torrent(PoseStack pose, MultiBufferSource buffers, int light, Vec3 tail, float width, float time,
                        Vec3 cam, long seed, float drain) {
        double full = Math.min(tail.length(), com.avatarbending.core.water.WaterTorrentRules.MAX_LENGTH);
        double startFrac = Math.max(0f, Math.min(0.97f, drain));
        double len = full * (1 - startFrac);
        if (len < 0.4) return;
        Vec3 axis = tail.scale(-1).normalize(); // tail -> head
        Vec3 start = axis.scale(-len);
        Vec3[] f = frame(axis);
        float phase = (seed % 1000) * 0.37f;
        int rows = Math.max(10, Math.min(60, (int) Math.round(len * 3.5) + 2));
        int cols = 16;
        double maxR = width * 0.5;
        float[] pos = new float[rows * cols * 3];
        for (int i = 0; i < rows; i++) {
            double s = len * i / (rows - 1);
            double r = torrentRadius(s, len, maxR);
            for (int j = 0; j < cols; j++) {
                double a = 2 * Math.PI * j / cols;
                double rr = r * torrentSurface(a, s, time, phase);
                double sd = Math.cos(a) * rr, up = Math.sin(a) * rr + torrentDrop(s);
                int o = (i * cols + j) * 3;
                pos[o] = (float) (start.x + f[0].x * s + f[1].x * sd + f[2].x * up);
                pos[o + 1] = (float) (start.y + f[0].y * s + f[1].y * sd + f[2].y * up);
                pos[o + 2] = (float) (start.z + f[0].z * s + f[1].z * sd + f[2].z * up);
            }
        }
        Vec3 mid = start.add(axis.scale(len * 0.5));
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            liquidTint = new float[] {0.14f, 0.38f, 0.78f};
            tintAlpha = 0f; // keep the body translucent (alpha from the base + fresnel)
            rimGain = 0.3f; // soft edge, no hard rim
            drawLiquid(pose, buffers, light, pos, grid(rows, cols, false, false), mid, time, cam, 0.66f, false);
            liquidTint = new float[] {1f, 1f, 1f};
            tintAlpha = 0.8f;
            // Foam streaks: short segments sliding along the surface, a little tube each (about 0.1 block).
            int strands = com.avatarbending.core.water.WaterTorrentRules.STRANDS;
            double period = 2.6, seg = 1.1;
            for (int k = 0; k < strands; k++) {
                double shift = ((time * 0.45 + k * 0.9) % period + period) % period;
                for (double s0 = shift - period; s0 < len; s0 += period) {
                    double a0 = Math.max(0, s0), a1 = Math.min(len, s0 + seg);
                    if (a1 - a0 < 0.25) continue;
                    int steps = 8;
                    double[][] c = new double[steps][3];
                    double[] radii = new double[steps];
                    for (int i = 0; i < steps; i++) {
                        double u = (double) i / (steps - 1);
                        double s = a0 + (a1 - a0) * u;
                        double r = torrentRadius(s, len, maxR);
                        double ang = com.avatarbending.core.water.WaterTorrentRules.twist(s / Math.max(1, len), len, time, k)
                                + phase;
                        double rr = r * torrentSurface(ang, s, time, phase) + 0.02;
                        double sd = Math.cos(ang) * rr, up = Math.sin(ang) * rr + torrentDrop(s);
                        c[i][0] = start.x + f[0].x * s + f[1].x * sd + f[2].x * up;
                        c[i][1] = start.y + f[0].y * s + f[1].y * sd + f[2].y * up;
                        c[i][2] = start.z + f[0].z * s + f[1].z * sd + f[2].z * up;
                        radii[i] = 0.07 * Math.sin(Math.PI * u) + 0.008;
                    }
                    drawLiquid(pose, buffers, light, tube(c, radii, 5), grid(steps, 5, false, false), mid, time, cam,
                            0.85f, false);
                }
            }
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
        }
    }

    /** Column radius {@code s} blocks from the hand end: 0.25 at the hands, full by 3 blocks, a rounded head. */
    static double torrentRadius(double s, double len, double maxR) {
        double w = Math.min(1.0, s / 3.0);
        double r = 0.25 + (maxR - 0.25) * w * w * (3 - 2 * w);
        double cap = Math.max(0.3, maxR);
        double toHead = len - s;
        if (toHead < cap) r *= Math.sqrt(Math.max(0, 1 - Math.pow((cap - toHead) / cap, 2)));
        return r + 0.01;
    }

    /** Surface wobble (about +-10 percent) of the column at angle {@code a}, {@code s} blocks out. */
    static double torrentSurface(double a, double s, float time, float phase) {
        return 1 + 0.1 * Math.cos(3 * a - s * 1.4 + time * 1.5 + phase) + 0.04 * Math.sin(s * 2.3 - time * 2.1);
    }

    /** The hand end sits at hand height, below the shot's line; it rises into the line over the first 4 blocks. */
    static double torrentDrop(double s) {
        double w = Math.min(1.0, s / 4.0);
        return -0.35 * (1 - w * w * (3 - 2 * w));
    }


    // ------------------------------------------------------------------ big-source ground wave and curtain

    /** Pale daylight water (#bfdded), the deep underside (#183062 lifted for the shading) and foam (#e1f0f7 to white). */
    private static final float[] WAVE_BODY_RGB = {0.78f, 0.90f, 0.97f};
    private static final float[] WAVE_DEEP_RGB = {0.50f, 0.70f, 0.90f};
    private static final float[] FOAM_RGB = {0.96f, 0.99f, 1f};
    /** The foam crest's tube radius: half of {@link com.avatarbending.core.water.BigWaterRules#WAVE_CREST}'s 0.25 block thickness, rounded up. */
    private static final double CREST_RADIUS = com.avatarbending.core.water.BigWaterRules.WAVE_CREST * 0.9;

    /**
     * The ground wave (round-2 item 02), {@code width} blocks across and {@code height} tall, standing on the floor at the
     * render origin with its crest toward {@code dir}. {@code lift[i]} is the floor height (blocks, relative to the origin)
     * under lateral sample {@code i}, so the whole front hugs a staircase. Four tubes stacked: a deep swell behind, the pale
     * body, a low spilling lip at the front and the white foam crest on top.
     */
    static void groundWave(PoseStack pose, MultiBufferSource buffers, int light, Vec3 dir, float width, float height,
                           double[] lift, float time, Vec3 cam, long seed) {
        Vec3 f = new Vec3(dir.x, 0, dir.z);
        f = f.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : f.normalize();
        Vec3 side = new Vec3(-f.z, 0, f.x);
        int n = lift.length;
        float phase = (seed % 1000) * 0.37f;
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            rimGain = 0.45f;
            // {back offset, centre height fraction, radius fraction, tint (0 deep, 1 body, 2 foam), alpha}
            // A wall profile (fight-feel 2.2): four thin tubes stacked up the face, leaning forward as they climb, at
            // the see-through alpha of the other water bodies, instead of two fat near-opaque tubes (dark grey lumps).
            double[][] layers = {
                    {-0.5, 0.20, 0.20, 0, 0.62},
                    {-0.25, 0.42, 0.21, 1, 0.58},
                    {0.0, 0.64, 0.20, 1, 0.58},
                    {0.4, 0.14, 0.13, 1, 0.55},
                    {0.12, 0.93, 0.0, 2, 0.85}};
            for (double[] ly : layers) {
                double[][] c = new double[n][3];
                double[] radii = new double[n];
                boolean crest = ly[3] == 2;
                for (int i = 0; i < n; i++) {
                    double t = n == 1 ? 0.5 : (double) i / (n - 1);
                    double u = (t - 0.5) * width;
                    double edge = 0.5 + 0.5 * Math.sqrt(Math.max(0, Math.sin(Math.PI * t))); // ends roll off
                    double wob = 1 + 0.07 * Math.sin(i * 0.9 - time * 0.8 + phase) + 0.04 * Math.sin(i * 2.3 + time * 1.3);
                    double cy = lift[i] + height * ly[1] * edge;
                    double fwd = ly[0] * (0.9 + 0.1 * Math.sin(time * 0.5 + i * 0.4));
                    if (crest) { // the crest curls forward over the front, breaking in time along its length
                        fwd += 0.18 * Math.sin(i * 0.7 - time * 0.9 + phase);
                        cy += 0.04 * Math.sin(i * 1.7 + time * 1.1);
                    }
                    c[i][0] = side.x * u + f.x * fwd;
                    c[i][1] = cy;
                    c[i][2] = side.z * u + f.z * fwd;
                    double r = crest ? CREST_RADIUS * (0.85 + 0.3 * Math.sin(i * 1.3 + time * 1.2 + phase))
                            : height * ly[2] * edge * wob;
                    radii[i] = Math.max(0.05, r);
                }
                liquidTint = ly[3] == 0 ? WAVE_DEEP_RGB : ly[3] == 1 ? WAVE_BODY_RGB : FOAM_RGB;
                tintAlpha = (float) ly[4];
                Vec3 mid = new Vec3(c[n / 2][0], c[n / 2][1], c[n / 2][2]);
                drawLiquid(pose, buffers, light, tube(c, radii, 10), grid(n, 10, false, false), mid, time, cam,
                        0.72f, false);
            }
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
        }
    }

    /** The crash ring's body (#46949c), its shade (#24656e), both lifted a little for the facet shading, and white foam. */
    private static final float[] CRASH_BODY_RGB = {0.52f, 0.94f, 1.0f};
    private static final float[] CRASH_SHADE_RGB = {0.30f, 0.70f, 0.76f};

    /**
     * The crash wave (round-2 item 09): a closed tube ring round the render origin, {@code radii[i]} out and standing on a
     * floor {@code lift[i]} above the origin at sample {@code i}, {@code height} tall. Five tubes: a dark shade tube low and
     * inside, the body, a spilling lip on the outside, and the white foam crest curling over the top.
     * {@code fade} 0..1 thins it out at the end of the run.
     */
    static void crashRing(PoseStack pose, MultiBufferSource buffers, int light, double[] radii, double[] lift, float height,
                          float fade, float time, Vec3 cam, long seed) {
        int n = radii.length;
        if (n < 3 || fade >= 1f) return;
        float phase = (seed % 1000) * 0.37f;
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            rimGain = 0.45f;
            // {inward offset, centre height fraction, radius fraction, tint (0 shade, 1 body, 2 foam), alpha}
            double[][] layers = {
                    {0.45, 0.22, 0.22, 0, 0.66},
                    {0.2, 0.46, 0.23, 1, 0.62},
                    {-0.05, 0.68, 0.20, 1, 0.6},
                    {-0.4, 0.16, 0.14, 2, 0.7},
                    {-0.15, 0.95, 0.0, 2, 0.95}};
            for (double[] ly : layers) {
                double[][] c = new double[n][3];
                double[] tr = new double[n];
                boolean crest = ly[3] == 2;
                for (int i = 0; i < n; i++) {
                    double a = 2 * Math.PI * (i + 0.5) / n;
                    double wob = 1 + 0.07 * Math.sin(i * 0.9 - time * 0.8 + phase) + 0.04 * Math.sin(i * 2.3 + time * 1.3);
                    double rr = Math.max(0.2, radii[i] - ly[0] * (0.9 + 0.1 * Math.sin(time * 0.5 + i * 0.4)));
                    double cy = lift[i] + height * ly[1];
                    if (crest) {
                        rr += 0.15 * Math.sin(i * 0.7 - time * 0.9 + phase);
                        cy += 0.04 * Math.sin(i * 1.7 + time * 1.1);
                    }
                    c[i][0] = Math.cos(a) * rr;
                    c[i][1] = cy;
                    c[i][2] = Math.sin(a) * rr;
                    double r = crest ? 1.8 * CREST_RADIUS * (0.85 + 0.3 * Math.sin(i * 1.3 + time * 1.2 + phase))
                            : height * ly[2] * wob;
                    tr[i] = Math.max(0.05, r * (1 - 0.6 * fade));
                }
                liquidTint = ly[3] == 0 ? CRASH_SHADE_RGB : ly[3] == 1 ? CRASH_BODY_RGB : FOAM_RGB;
                tintAlpha = (float) ly[4] * (1 - 0.8f * fade);
                Vec3 mid = new Vec3(c[0][0], c[0][1], c[0][2]);
                drawLiquid(pose, buffers, light, tube(c, tr, 10), grid(n, 10, true, false), mid, time, cam, 0.72f, false);
            }
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
        }
    }

    /**
     * The water curtain (round-2 item 13): a thick wall of translucent water {@code width} blocks wide and {@code height} tall
     * (already scaled by its rise) standing at the render origin and leaning forward toward {@code facing} by {@code leanDeg}
     * about its foot, white foam along its top edge and strands of foam pouring down its face. {@code fade} 0..1 spreads the
     * fallen water thin and wide until it is gone.
     */
    static void curtain(PoseStack pose, MultiBufferSource buffers, int light, Vec3 facing, float width, float height,
                        float leanDeg, float fade, float time, Vec3 cam, long seed) {
        if (height < 0.05f || fade >= 1f) return;
        Vec3 f = new Vec3(facing.x, 0, facing.z);
        f = f.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : f.normalize();
        Vec3 side = new Vec3(-f.z, 0, f.x);
        double a = Math.toRadians(leanDeg), sa = Math.sin(a), ca = Math.cos(a);
        double half = width * 0.5 * (1 + 0.35 * fade);
        double th = 0.38 * (1 - 0.85 * fade);
        float phase = (seed % 1000) * 0.37f;
        int rows = 14, cols = 28;
        float[] pos = new float[rows * cols * 3];
        for (int r = 0; r < rows; r++) {
            double v = height * r / (rows - 1.0);
            for (int k = 0; k < cols; k++) {
                double phi = 2 * Math.PI * k / cols;
                double cs = Math.cos(phi), sn = Math.sin(phi);
                double u = Math.signum(cs) * Math.pow(Math.abs(cs), 0.3) * half; // a boxy section: flat faces, round edges
                double t = Math.signum(sn) * Math.pow(Math.abs(sn), 0.6) * th
                        * (1 + 0.14 * Math.sin(u * 2.4 + v * 1.7 - time * 0.9 + phase));
                // water falling down the face: ripples running down
                t += 0.05 * Math.sin(u * 5.0 + v * 3.0 + time * 1.6 + phase) * (sn > 0 ? 1 : -1);
                double fw = v * sa + t * ca, up = v * ca - t * sa;
                int o = (r * cols + k) * 3;
                pos[o] = (float) (side.x * u + f.x * fw);
                pos[o + 1] = (float) up;
                pos[o + 2] = (float) (side.z * u + f.z * fw);
            }
        }
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            liquidTint = new float[] {0.52f, 0.72f, 0.88f};
            tintAlpha = 0.62f * (1 - fade);
            rimGain = 0.4f;
            Vec3 mid = new Vec3(f.x * height * 0.5 * sa, height * 0.5 * ca, f.z * height * 0.5 * sa);
            drawLiquid(pose, buffers, light, pos, grid(rows, cols, false, false), mid, time, cam, 0.6f * (1 - fade), false);
            liquidTint = FOAM_RGB;
            tintAlpha = 0.9f * (1 - fade);
            // Foam along the top edge.
            int n = 18;
            double[][] c = new double[n][3];
            double[] radii = new double[n];
            for (int i = 0; i < n; i++) {
                double u = (i / (n - 1.0) - 0.5) * 2 * half;
                double bump = 0.05 * Math.sin(i * 1.9 - time * 0.7 + phase);
                double fw = height * sa + (th * 0.4 + bump) * ca, up = height * ca - (th * 0.4 + bump) * sa;
                c[i][0] = side.x * u + f.x * fw;
                c[i][1] = up;
                c[i][2] = side.z * u + f.z * fw;
                radii[i] = 0.2 * (0.85 + 0.25 * Math.sin(i * 1.3 + time * 1.1 + phase)) * (1 - 0.6 * fade);
            }
            drawLiquid(pose, buffers, light, tube(c, radii, 7), grid(n, 7, false, false), mid, time, cam, 0.85f, false);
            // Foam strands pouring down the front face.
            for (int k = 0; k < 6; k++) {
                double u = (k - 2.5) * (half * 0.36) + 0.25 * Math.sin(k * 2.1 + phase);
                double shift = ((time * 0.045 + k * 0.173 + phase * 0.1) % 1 + 1) % 1;
                double v1 = height * (1 - shift), v0 = Math.max(0, v1 - 1.9);
                if (v1 - v0 < 0.3) continue;
                int steps = 7;
                double[][] sc = new double[steps][3];
                double[] sr = new double[steps];
                for (int i = 0; i < steps; i++) {
                    double q = i / (steps - 1.0);
                    double v = v0 + (v1 - v0) * q;
                    double fw = v * sa + (th + 0.03) * ca, up = v * ca - (th + 0.03) * sa;
                    sc[i][0] = side.x * u + f.x * fw;
                    sc[i][1] = up;
                    sc[i][2] = side.z * u + f.z * fw;
                    sr[i] = 0.09 * Math.sin(Math.PI * q) + 0.012;
                }
                drawLiquid(pose, buffers, light, tube(sc, sr, 5), grid(steps, 5, false, false), mid, time, cam, 0.85f, false);
            }
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
        }
    }

    /**
     * The liquid shield (CF2): a wall of water, a thick translucent lens of radius {@code radius} standing at the render origin
     * with its face toward {@code facing}: body colour (a deeper blue than the sky), depth (both faces, so the far side shows
     * through the near one), a slow ripple and a bright foam rim tube round its edge. Seen edge-on it is still a slab, not a line.
     */
    static void shieldDisc(PoseStack pose, MultiBufferSource buffers, int light, Vec3 facing, float radius, float time,
                           Vec3 cam, long seed) {
        if (radius < 0.1f) return;
        Vec3[] f = frame(facing.lengthSqr() < 1e-9 ? new Vec3(0, 0, 1) : facing.normalize()); // {n, side, up}
        Vec3 n = f[0], u = f[1], v = f[2];
        float phase = (seed % 1000) * 0.37f;
        double half = Math.max(0.22, radius * 0.16); // half thickness at the middle
        int rows = 13, cols = 30;
        float[] pos = new float[rows * cols * 3];
        for (int r = 0; r < rows; r++) {
            double phi = Math.PI * r / (rows - 1.0);
            // A flattened lens: the rim is rounded off (the 0.9 power keeps the edge blunt), the middle is thick.
            double rho = Math.signum(Math.sin(phi)) * Math.pow(Math.abs(Math.sin(phi)), 0.55) * radius;
            double h = Math.cos(phi) * half;
            for (int k = 0; k < cols; k++) {
                double a = 2 * Math.PI * k / cols;
                double x = Math.cos(a) * rho, y = Math.sin(a) * rho;
                double ripple = 0.03 * Math.sin(x * 3.1 + y * 2.3 - time * 0.8 + phase) * Math.sin(phi);
                int o = (r * cols + k) * 3;
                double hh = h + ripple;
                pos[o] = (float) (u.x * x + v.x * y + n.x * hh);
                pos[o + 1] = (float) (u.y * x + v.y * y + n.y * hh);
                pos[o + 2] = (float) (u.z * x + v.z * y + n.z * hh);
            }
        }
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            liquidTint = new float[] {0.30f, 0.56f, 0.86f};
            tintAlpha = 0.8f;
            rimGain = 1.1f;
            drawLiquid(pose, buffers, light, pos, grid(rows, cols, false, false), Vec3.ZERO, time, cam, 0.78f, false);
            // The bright rim: a foam tube round the edge.
            liquidTint = FOAM_RGB;
            tintAlpha = 0.95f;
            int m = 30;
            double[][] c = new double[m + 1][3];
            double[] radii = new double[m + 1];
            for (int i = 0; i <= m; i++) {
                double a = 2 * Math.PI * (i % m) / m;
                double bump = 0.1 * Math.sin(i * 1.7 - time * 0.6 + phase);
                double x = Math.cos(a) * radius, y = Math.sin(a) * radius;
                c[i][0] = u.x * x + v.x * y;
                c[i][1] = u.y * x + v.y * y;
                c[i][2] = u.z * x + v.z * y;
                radii[i] = 0.09 * (1 + bump);
            }
            drawLiquid(pose, buffers, light, tube(c, radii, 6), grid(m + 1, 6, false, false), Vec3.ZERO, time, cam, 0.9f, false);
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
        }
    }

    /**
     * One ring of water round the body: a closed tube of radius {@code radius} about the vertical
     * axis (tilted a little by {@code tiltX} / {@code tiltZ}) at {@code centre}, thicker in a head
     * that orbits it ({@code head} radians) so the water visibly circulates, with a slow ripple
     * running round it. {@code razor}: a thin ice blade with teeth, drawn as ice.
     */
    static void ring(PoseStack pose, MultiBufferSource buffers, int light, Vec3 centre, float radius, float tiltX,
                     float tiltZ, double head, boolean razor, float time, Vec3 cam) {
        Vec3 n = new Vec3(tiltX, 1, tiltZ).normalize();
        Vec3[] f = frame(n); // {n, side, up}: side and up span the ring's plane
        Vec3 u = f[1], v = f[2];
        int segs = razor ? 56 : 44;
        int sides = razor ? 4 : 8;
        float[] pos = new float[segs * sides * 3];
        for (int j = 0; j < segs; j++) {
            double a = 2 * Math.PI * j / segs;
            double bulge = Math.pow(Math.max(0, Math.cos(a - head)), 6);
            double t = razor ? 0.15 * (1 + 0.9 * Math.pow(Math.max(0, Math.sin(14 * a)), 2))
                    : 0.14 * (1 + 0.6 * bulge + 0.14 * Math.sin(5 * a - time * 0.4));
            for (int k = 0; k < sides; k++) {
                double d, h;
                if (razor) {
                    double[][] dia = {{1.0, 0.0}, {0.0, 0.2}, {-0.55, 0.0}, {0.0, -0.2}};
                    d = dia[k][0] * t;
                    h = dia[k][1] * t * 0.9;
                } else {
                    double phi = 2 * Math.PI * k / sides;
                    d = Math.cos(phi) * t;
                    h = Math.sin(phi) * t * 0.9;
                }
                double rr = radius + d;
                double cx = Math.cos(a), cz = Math.sin(a);
                int o = (j * sides + k) * 3;
                pos[o] = (float) (centre.x + (u.x * cx + v.x * cz) * rr + n.x * h);
                pos[o + 1] = (float) (centre.y + (u.y * cx + v.y * cz) * rr + n.y * h);
                pos[o + 2] = (float) (centre.z + (u.z * cx + v.z * cz) * rr + n.z * h);
            }
        }
        if (razor) {
            drawIce(pose, buffers, light, pos, grid(segs, sides, true, true), centre, 0.5f, cam, 1f, ICE_RGB, 0f);
        } else {
            drawLiquid(pose, buffers, light, pos, grid(segs, sides, true, false, true), centre, time, cam, 0.62f, false);
        }
    }

    /**
     * The crescent water blade (round-1 item 03): a flat ribbon through the points of
     * {@link com.avatarbending.core.water.WaterCrescentRules#arcPoints} (the tip of the leading edge at the render
     * origin, the wings trailing behind it), {@link com.avatarbending.core.water.WaterCrescentRules#WIDTH} thick and
     * tapering to a point at both wings, pale cyan, with a thin bright white tube along the leading edge.
     */
    static void crescent(PoseStack pose, MultiBufferSource buffers, int light, Vec3 heading, Vec3 cam) {
        int n = 17; // the 8 control points, drawn smoothly
        double[][] arc = com.avatarbending.core.water.WaterCrescentRules.arcPoints(heading.x, heading.y, heading.z,
                com.avatarbending.core.water.WaterCrescentRules.TILT_DEGREES,
                com.avatarbending.core.water.WaterCrescentRules.RADIUS,
                com.avatarbending.core.water.WaterCrescentRules.ARC_DEGREES, n);
        double[][] fr = com.avatarbending.core.water.WaterCrescentRules.frame(heading.x, heading.y, heading.z,
                com.avatarbending.core.water.WaterCrescentRules.TILT_DEGREES);
        double radius = com.avatarbending.core.water.WaterCrescentRules.RADIUS;
        // The circle's centre sits one radius behind the tip.
        double[] centre = {-fr[0][0] * radius, -fr[0][1] * radius, -fr[0][2] * radius};
        // A tube along the arc (0.25 across at its middle, tapering to a point at each wing), so it reads from every
        // side; a thinner white tube rides the leading (outer) edge.
        double[][] spine = new double[n][3];
        double[][] edge = new double[n][3];
        double[] rBody = new double[n];
        double[] rEdge = new double[n];
        for (int i = 0; i < n; i++) {
            double s = i / (double) (n - 1);
            double taper = Math.pow(Math.max(0, Math.sin(Math.PI * s)), 0.7);
            double rx = arc[i][0] - centre[0], ry = arc[i][1] - centre[1], rz = arc[i][2] - centre[2];
            double rl = Math.sqrt(rx * rx + ry * ry + rz * rz);
            rx /= rl; ry /= rl; rz /= rl;
            double half = com.avatarbending.core.water.WaterCrescentRules.WIDTH * 0.5 * taper;
            double halfE = com.avatarbending.core.water.WaterCrescentRules.EDGE_WIDTH * 0.5 * taper;
            spine[i] = new double[]{arc[i][0] - rx * half * 0.6, arc[i][1] - ry * half * 0.6, arc[i][2] - rz * half * 0.6};
            edge[i] = new double[]{arc[i][0] + rx * halfE * 0.5, arc[i][1] + ry * halfE * 0.5, arc[i][2] + rz * halfE * 0.5};
            rBody[i] = Math.max(0.01, half);
            rEdge[i] = Math.max(0.01, halfE);
        }
        drawFlatColour(pose, buffers, light, tube(spine, rBody, 8), grid(n, 8, false, false), 0xBDEBF2, 0.85f);
        drawFlatColour(pose, buffers, light, tube(edge, rEdge, 6), grid(n, 6, false, false), 0xFFFFFF, 0.97f);
    }

    /**
     * Pakku's snare ring (round-2 item 01): a closed round tube ({@link WaterSnareRules#TUBE_THICKNESS} thick, a real
     * torus with a circular section) of major radius {@code radius} round the render origin, in the plane
     * perpendicular to {@code normal} (tilted and precessing, the caller's job). Opaque and glossy: lit per vertex from
     * the shade through the body to the highlight ({@link WaterSnareRules#colourAt}), with a bright specular spot.
     */
    static void snareRing(PoseStack pose, MultiBufferSource buffers, int light, float radius, Vec3 normal, float time,
                          Vec3 cam) {
        if (radius < 0.05f) return;
        Vec3[] f = frame(normal);
        Vec3 n = f[0], u = f[1], v = f[2];
        int segs = 56, sides = 14;
        double tube = WaterSnareRules.TUBE_THICKNESS * 0.5;
        // The tube swells a little where it closes (it is tightening): never thinner than the spec.
        float[] pos = new float[segs * sides * 3];
        float[] nrm = new float[segs * sides * 3];
        for (int j = 0; j < segs; j++) {
            double a = 2 * Math.PI * j / segs;
            double ripple = 1 + 0.05 * Math.sin(5 * a - time * 0.35);
            Vec3 c = u.scale(Math.cos(a)).add(v.scale(Math.sin(a)));
            for (int k = 0; k < sides; k++) {
                double phi = 2 * Math.PI * k / sides;
                Vec3 out = c.scale(Math.cos(phi)).add(n.scale(Math.sin(phi)));
                Vec3 p = c.scale(radius).add(out.scale(tube * ripple));
                int o = (j * sides + k) * 3;
                pos[o] = (float) p.x; pos[o + 1] = (float) p.y; pos[o + 2] = (float) p.z;
                nrm[o] = (float) out.x; nrm[o + 1] = (float) out.y; nrm[o + 2] = (float) out.z;
            }
        }
        int[] tri = grid(segs, sides, true, false, true);
        PoseStack.Pose last = pose.last();
        TextureAtlasSprite white = sprite(WHITE);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        Vec3 sun = new Vec3(0.45, 0.8, 0.35).normalize();
        float uu = white.getU(8), vv = white.getV(8);
        int lit = Math.max(light, 0xC800C8);
        for (int t = 0; t < tri.length; t += 3) {
            for (int q = 0; q < 4; q++) {
                int i = tri[t + Math.min(q, 2)];
                float nx = nrm[i * 3], ny = nrm[i * 3 + 1], nz = nrm[i * 3 + 2];
                double diffuse = 0.5 + 0.5 * (nx * sun.x + ny * sun.y + nz * sun.z);
                double vx = cam.x - pos[i * 3], vy = cam.y - pos[i * 3 + 1], vz = cam.z - pos[i * 3 + 2];
                double vl = Math.max(1e-6, Math.sqrt(vx * vx + vy * vy + vz * vz));
                double facing = (nx * vx + ny * vy + nz * vz) / vl;
                double hx = sun.x + vx / vl, hy = sun.y + vy / vl, hz = sun.z + vz / vl;
                double hl = Math.max(1e-6, Math.sqrt(hx * hx + hy * hy + hz * hz));
                double spec = Math.pow(Math.max(0, (nx * hx + ny * hy + nz * hz) / hl), 28);
                double rim = Math.pow(1 - Math.min(1, Math.abs(facing)), 2);
                double l = Math.min(1.0, 0.18 + 0.62 * diffuse + 0.2 * rim + 0.55 * spec);
                int rgb = WaterSnareRules.colourAt(l);
                vc.vertex(last.pose(), pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f)
                        .uv(uu, vv).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lit)
                        .normal(last.normal(), nx, ny, nz).endVertex();
            }
        }
    }

    /**
     * The Ocean Spirit's tendril (round-2 item 16): an opaque, glossy tube of dark water ({@link SpiritTendrilRules#BODY_RGB}
     * lit down to the shade {@link SpiritTendrilRules#SHADE_RGB}) that rises from the render origin (the water), arches
     * over to the offender whose feet are at {@code toTarget} and winds down their body in coils, covered in glowing
     * {@link SpiritTendrilRules#SPOT_RGB} blotches like koi markings. {@code age} (ticks, with the partial tick) sets how far it
     * has reached; {@code seed} picks the spots.
     */
    static void spiritTendril(PoseStack pose, MultiBufferSource buffers, int light, Vec3 toTarget, float age, float time,
                              Vec3 cam, long seed) {
        double reach = SpiritTendrilRules.reach(age);
        if (reach < 0.03) return;
        int n = 48, sides = 14;
        double[][] c = SpiritTendrilRules.spine(toTarget.x, toTarget.y, toTarget.z, reach, n, time * 0.04);
        double[] radii = new double[n];
        for (int i = 0; i < n; i++) {
            double s = reach * i / (n - 1.0);
            double tip = 0.45 + 0.55 * Math.min(1.0, (n - 1 - i) / 4.0); // a rounded tip, never a blunt cut
            radii[i] = SpiritTendrilRules.radiusAt(s) * tip * (1 + 0.04 * Math.sin(s * 30 - time * 0.3));
        }
        float[] pos = tube(c, radii, sides);
        float[] nrm = new float[pos.length];
        for (int i = 0; i < n; i++) {
            for (int k = 0; k < sides; k++) {
                int o = (i * sides + k) * 3;
                double ox = pos[o] - c[i][0], oy = pos[o + 1] - c[i][1], oz = pos[o + 2] - c[i][2];
                double l = Math.max(1e-6, Math.sqrt(ox * ox + oy * oy + oz * oz));
                nrm[o] = (float) (ox / l); nrm[o + 1] = (float) (oy / l); nrm[o + 2] = (float) (oz / l);
            }
        }
        int[] tri = grid(n, sides, false, false, true);
        PoseStack.Pose last = pose.last();
        TextureAtlasSprite white = sprite(WHITE);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        Vec3 sun = new Vec3(0.45, 0.8, 0.35).normalize();
        float uu = white.getU(8), vv = white.getV(8);
        int lit = Math.max(light, 0xB000B0);
        for (int t = 0; t < tri.length; t += 3) {
            for (int q = 0; q < 4; q++) {
                int i = tri[t + Math.min(q, 2)];
                float nx = nrm[i * 3], ny = nrm[i * 3 + 1], nz = nrm[i * 3 + 2];
                double diffuse = 0.5 + 0.5 * (nx * sun.x + ny * sun.y + nz * sun.z);
                double vx = cam.x - pos[i * 3], vy = cam.y - pos[i * 3 + 1], vz = cam.z - pos[i * 3 + 2];
                double vl = Math.max(1e-6, Math.sqrt(vx * vx + vy * vy + vz * vz));
                double hx = sun.x + vx / vl, hy = sun.y + vy / vl, hz = sun.z + vz / vl;
                double hl = Math.max(1e-6, Math.sqrt(hx * hx + hy * hy + hz * hz));
                double spec = Math.pow(Math.max(0, (nx * hx + ny * hy + nz * hz) / hl), 22);
                double l = Math.min(1.0, 0.1 + 0.78 * diffuse + 0.3 * spec);
                int rgb = SpiritTendrilRules.colourAt(l);
                vc.vertex(last.pose(), pos[i * 3], pos[i * 3 + 1], pos[i * 3 + 2])
                        .color((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f, 1f)
                        .uv(uu, vv).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(lit)
                        .normal(last.normal(), nx, ny, nz).endVertex();
            }
        }
        // The glowing blotches: round patches wrapped onto the tube's surface, bright cyan at the middle fading to the rim.
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        int count = SpiritTendrilRules.spotCount(seed);
        float cr = (SpiritTendrilRules.SPOT_RGB >> 16 & 255) / 255f, cg = (SpiritTendrilRules.SPOT_RGB >> 8 & 255) / 255f,
                cb = (SpiritTendrilRules.SPOT_RGB & 255) / 255f;
        for (int s = 0; s < count; s++) {
            double[] spot = SpiritTendrilRules.spot(seed, s);
            if (spot[0] > reach) continue;
            int i = (int) Math.round(spot[0] / reach * (n - 1));
            i = Math.max(1, Math.min(n - 2, i));
            Vec3 tangent = new Vec3(c[i + 1][0] - c[i - 1][0], c[i + 1][1] - c[i - 1][1], c[i + 1][2] - c[i - 1][2]);
            if (tangent.lengthSqr() < 1e-9) continue;
            tangent = tangent.normalize();
            Vec3 ref = Math.abs(tangent.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 side = tangent.cross(ref).normalize();
            Vec3 up = side.cross(tangent).normalize();
            Vec3 centre = new Vec3(c[i][0], c[i][1], c[i][2]);
            double r = radii[i] + 0.02;
            double half = spot[2] * 0.5;
            float pulse = (float) (0.8 + 0.2 * Math.sin(time * 0.12 + s * 1.7));
            int rim = 10;
            for (int k = 0; k < rim; k++) {
                double a0 = 2 * Math.PI * k / rim, a1 = 2 * Math.PI * (k + 1) / rim;
                Vec3 p0 = patch(centre, tangent, side, up, r, spot[1], half * Math.cos(a0), half * Math.sin(a0));
                Vec3 p1 = patch(centre, tangent, side, up, r, spot[1], half * Math.cos(a1), half * Math.sin(a1));
                Vec3 pc = patch(centre, tangent, side, up, r + 0.01, spot[1], 0, 0);
                float e = 0.3f * pulse;
                Vec3 nrmv = pc.subtract(centre).normalize();
                float[][] verts = {{(float) pc.x, (float) pc.y, (float) pc.z, pulse}, {(float) pc.x, (float) pc.y, (float) pc.z, pulse},
                        {(float) p1.x, (float) p1.y, (float) p1.z, e}, {(float) p0.x, (float) p0.y, (float) p0.z, e}};
                for (int pass = 0; pass < 2; pass++) { // both windings: the glow type culls back faces
                    for (int vi = 0; vi < 4; vi++) {
                        float[] v = verts[pass == 0 ? vi : (vi == 2 ? 3 : vi == 3 ? 2 : vi)];
                        glow.vertex(m, v[0], v[1], v[2]).color(cr * v[3], cg * v[3], cb * v[3], 1f).uv(uu, vv)
                                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                                .normal(nm, (float) nrmv.x, (float) nrmv.y, (float) nrmv.z).endVertex();
                    }
                }
            }
        }
    }

    /** A point on the tendril's surface: the spine point {@code centre}, moved {@code along} its tangent and {@code arc} round it from angle {@code phi}. */
    private static Vec3 patch(Vec3 centre, Vec3 tangent, Vec3 side, Vec3 up, double radius, double phi, double along,
                              double arc) {
        double ang = phi + arc / Math.max(0.2, radius);
        Vec3 out = side.scale(Math.cos(ang)).add(up.scale(Math.sin(ang)));
        return centre.add(tangent.scale(along)).add(out.scale(radius));
    }

    /**
     * Suspended rain: {@code count} hanging droplets filling a disc of {@code radius} round the
     * origin from {@code below} to {@code above} (blocks, relative to the origin). {@code age} ticks
     * since the cast: for the first {@code settle} ticks the drops still fall and slow to a stop, then
     * they hang, shivering slightly, each glinting on its own beat.
     */
    static void droplets(PoseStack pose, MultiBufferSource buffers, int light, float radius, float below,
                         float above, int count, float age, float settle, float time, Vec3 cam, long seed) {
        TextureAtlasSprite white = sprite(WHITE);
        float u = white.getU(8), vv = white.getV(8);
        VertexConsumer body = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        VertexConsumer glow = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        java.util.Random rnd = new java.util.Random(seed * 31 + 7);
        float s = settle <= 0 ? 1f : Math.max(0f, Math.min(1f, age / settle));
        float fall = (1 - s) * (1 - s) * 1.6f;
        // The frost flash: a short bright pulse as the drops lock (about 0.3 s, six ticks, centred on the stop).
        float flash = settle <= 0 ? 0f : Math.max(0f, 1f - Math.abs(age - settle - 1f) / 3f);
        double[] ca = new double[8], sa = new double[8];
        for (int k = 0; k < 8; k++) {
            ca[k] = Math.cos(Math.PI * 2 * k / 8);
            sa[k] = Math.sin(Math.PI * 2 * k / 8);
        }
        for (int i = 0; i < count; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            double rad = radius * Math.sqrt(rnd.nextDouble());
            double y0 = below + (above - below) * rnd.nextDouble();
            float size = 0.055f + 0.04f * rnd.nextFloat(); // bead radius in blocks: 0.11-0.19 across, readable at 10 blocks
            float tw = rnd.nextFloat() * 6.28f;
            double x = rad * Math.cos(ang), z = rad * Math.sin(ang);
            // Nothing hangs right in front of the lens: a bead that close would fill the frame.
            double dx = x - cam.x, dy = y0 - cam.y, dz = z - cam.z;
            if (dx * dx + dy * dy + dz * dz < 20.25) continue;
            double y = y0 + fall * (0.6 + 0.8 * ((i * 37) % 10) / 10.0) + 0.025 * Math.sin(time * 0.15 + tw) * s;
            // Falling drops are thin blue streaks; as they slow they swell into round ice beads (a frost flash as they lock).
            float stretch = 1f + 3.5f * (1 - s) * (1 - s);
            float wide = (0.45f + 0.55f * s) * (1f + 0.35f * flash);
            float rBead = size * (1f + 0.3f * flash);
            float top = rBead * stretch, eq = rBead * wide;
            float cr = 0.4f + 0.25f * s + 0.3f * flash, cg = 0.68f + 0.15f * s + 0.12f * flash, cb = 1f;
            float alpha = 0.55f + 0.3f * s;
            float glint = (float) (0.3 + 0.5 * Math.max(0, Math.sin(time * 0.12 + tw))) * s + 0.9f * flash;
            float yc = (float) y;
            float yr = 0.6f * top;
            float er = 0.8f * eq;
            for (int k = 0; k < 8; k++) {
                int k1 = (k + 1) % 8;
                float ax = (float) (x + ca[k] * er), az = (float) (z + sa[k] * er);
                float bx = (float) (x + ca[k1] * er), bz = (float) (z + sa[k1] * er);
                float cx = (float) (x + ca[k] * eq), cz = (float) (z + sa[k] * eq);
                float ex = (float) (x + ca[k1] * eq), ez = (float) (z + sa[k1] * eq);
                // Round-shouldered ice bead: pole, a shoulder ring, the equator, a lower shoulder ring, pole.
                quad(body, m, nm, u, vv, light, cr, cg, cb, alpha,
                        (float) x, yc + top, (float) z, ax, yc + yr, az, bx, yc + yr, bz, bx, yc + yr, bz);
                quad(body, m, nm, u, vv, light, cr, cg, cb, alpha,
                        ax, yc + yr, az, cx, yc, cz, ex, yc, ez, bx, yc + yr, bz);
                quad(body, m, nm, u, vv, light, cr, cg, cb, alpha,
                        cx, yc, cz, ax, yc - yr, az, bx, yc - yr, bz, ex, yc, ez);
                quad(body, m, nm, u, vv, light, cr, cg, cb, alpha,
                        (float) x, yc - top, (float) z, bx, yc - yr, bz, ax, yc - yr, az, ax, yc - yr, az);
                if (glint > 0.02f) {
                    float gl = Math.min(1f, glint);
                    quad(glow, m, nm, u, vv, 0xF000F0, 0.6f * gl, 0.85f * gl, 1f * gl, 1f,
                            (float) x, yc + top * 1.02f, (float) z, ax, yc + yr, az, bx, yc + yr, bz, bx, yc + yr, bz);
                    quad(glow, m, nm, u, vv, 0xF000F0, 0.5f * gl, 0.75f * gl, 1f * gl, 1f,
                            ax, yc + yr, az, cx, yc, cz, ex, yc, ez, bx, yc + yr, bz);
                }
            }
        }
    }

    private static void quad(VertexConsumer vc, Matrix4f m, Matrix3f nm, float u, float v, int light, float r, float g,
                             float b, float a, float x0, float y0, float z0, float x1, float y1, float z1, float x2,
                             float y2, float z2, float x3, float y3, float z3) {
        float[][] p = {{x0, y0, z0}, {x1, y1, z1}, {x2, y2, z2}, {x3, y3, z3}};
        float ux = x1 - x0, uy = y1 - y0, uz = z1 - z0, wx = x2 - x0, wy = y2 - y0, wz = z2 - z0;
        float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        float l = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (l < 1e-9f) { nx = 0; ny = 1; nz = 0; } else { nx /= l; ny /= l; nz /= l; }
        for (float[] q : p) {
            vc.vertex(m, q[0], q[1], q[2]).color(r, g, b, a).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light).normal(nm, nx, ny, nz).endVertex();
        }
    }

    /**
     * A tube of circular cross-section ({@code sides} vertices) of per-point {@code radii} along the
     * polyline {@code c}; the vertex grid is (point * sides + side), ready for {@link #grid}.
     */
    static float[] tube(double[][] c, double[] radii, int sides) {
        int n = c.length;
        float[] out = new float[n * sides * 3];
        for (int i = 0; i < n; i++) {
            double[] a = c[Math.max(0, i - 1)], b = c[Math.min(n - 1, i + 1)];
            double tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2];
            double tl = Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (tl < 1e-9) { tx = 0; ty = 1; tz = 0; tl = 1; }
            tx /= tl; ty /= tl; tz /= tl;
            double rx = Math.abs(ty) > 0.9 ? 1 : 0, ry = Math.abs(ty) > 0.9 ? 0 : 1;
            // side = t x ref, up = side x t
            double sx = ty * 0 - tz * ry, sy = tz * rx - tx * 0, sz = tx * ry - ty * rx;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1e-9) { sx = 1; sy = 0; sz = 0; sl = 1; }
            sx /= sl; sy /= sl; sz /= sl;
            double vx = sy * tz - sz * ty, vy = sz * tx - sx * tz, vz = sx * ty - sy * tx;
            for (int k = 0; k < sides; k++) {
                double phi = 2 * Math.PI * k / sides;
                double cs = Math.cos(phi) * radii[i], sn = Math.sin(phi) * radii[i];
                int o = (i * sides + k) * 3;
                out[o] = (float) (c[i][0] + sx * cs + vx * sn);
                out[o + 1] = (float) (c[i][1] + sy * cs + vy * sn);
                out[o + 2] = (float) (c[i][2] + sz * cs + vz * sn);
            }
        }
        return out;
    }

    /**
     * One water-cloak tendril: a glossy, translucent water-blue tube of circular section along {@code c} (render-origin relative)
     * with per-point {@code radii}, white specular streaks from the gloss shell.
     */
    static void tendril(PoseStack pose, MultiBufferSource buffers, int light, double[][] c, double[] radii, float time,
                        Vec3 cam) {
        float[] prevTint = liquidTint;
        float prevAlpha = tintAlpha;
        float prevRim = rimGain;
        try {
            liquidTint = new float[] {0.31f, 0.62f, 0.85f}; // water blue, about #4f9fd8
            tintAlpha = 0f; // translucent body (alpha from the base plus fresnel: clearer in the middle, brighter rim)
            rimGain = 1.6f;
            Vec3 mid = new Vec3(c[c.length / 2][0], c[c.length / 2][1], c[c.length / 2][2]);
            drawLiquid(pose, buffers, light, tube(c, radii, 8), grid(c.length, 8, false, false), mid, time, cam, 0.55f, false);
        } finally {
            liquidTint = prevTint;
            tintAlpha = prevAlpha;
            rimGain = prevRim;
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
