package com.avatarbending.client.water;

import com.avatarbending.core.water.IceNeedleRules;
import com.avatarbending.core.water.IcePrisonRules;
import com.avatarbending.entity.water.IceShellConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Draws the smooth look of #8 Ice Prison ({@link IceShellConstruct}) over the real ice blocks, entirely from the
 * client's own tick count:
 * <ul>
 *   <li><b>Dome</b>: a translucent water envelope (a smooth hemisphere shell) rises around the target and closes over
 *       it; then the freeze climbs from the bottom up, turning the same shell into glassy pale-blue ice, with a
 *       bright frost band riding the freezing edge and a flash when the freeze begins. It fades as the blocks melt.</li>
 *   <li><b>Encasement</b>: a sheaf of tall tapered ice needles leaning out round the body, taller than the head,
 *       opaque white-blue (see {@link IceNeedleRules}); they shoot up from the floor in the first ticks.</li>
 * </ul>
 */
public class IceShellRenderer extends EntityRenderer<IceShellConstruct> {
    private static final ResourceLocation WATER_STILL = new ResourceLocation("minecraft", "block/water_still");
    private static final ResourceLocation ICE = new ResourceLocation("minecraft", "block/ice");
    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "block/white_concrete");
    private static final Vec3 LIGHT = new Vec3(0.35, 1.0, 0.3).normalize();

    private static final float[] WATER_RGB = {0.16f, 0.46f, 1.0f};
    private static final float[] ICE_RGB = {0.62f, 0.9f, 1.0f};

    public IceShellRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(IceShellConstruct entity, Frustum frustum, double x, double y, double z) {
        return true; // the shell is far bigger than its entity box
    }

    @Override
    public ResourceLocation getTextureLocation(IceShellConstruct entity) { return InventoryMenu.BLOCK_ATLAS; }

    // ------------------------------------------------------------------ a lit surface grid

    /** A surface of {@code rows x cols} vertices (columns wrap), with a per-vertex colour and ice weight. */
    private static final class Grid {
        final int rows, cols;
        final float[] p, n, c, ice;
        final boolean flat;

        Grid(int rows, int cols, boolean flat) {
            this.rows = rows;
            this.cols = cols;
            this.flat = flat;
            p = new float[rows * cols * 3];
            n = new float[rows * cols * 3];
            c = new float[rows * cols * 4];
            ice = new float[rows * cols];
        }

        int idx(int i, int j) { return i * cols + (j % cols); }
    }

    private static TextureAtlasSprite sprite(ResourceLocation id) {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id);
    }

    /** The one frozen material of the dome and the encasement: pale cyan-white, lit from above. */
    private static float iceTone(int k, float ndl) {
        return Math.min(1f, (0.45f * ICE_RGB[k] + 0.55f) * (0.97f + 0.1f * ndl));
    }

    private static float smooth(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3 - 2 * x);
    }

    /**
     * Shades every vertex: base colour by its ice weight (water blue -> pale ice), lit from above, pulled toward sky-pale
     * and more opaque at grazing angles; {@code alphaWater} / {@code alphaIce} are the head-on opacities.
     */
    private static void shade(Grid g, Vec3 cam, float alphaWater, float alphaIce, float fade, float facetVariance) {
        for (int v = 0; v < g.rows * g.cols; v++) {
            float nx = g.n[v * 3], ny = g.n[v * 3 + 1], nz = g.n[v * 3 + 2];
            double vx = cam.x - g.p[v * 3], vy = cam.y - g.p[v * 3 + 1], vz = cam.z - g.p[v * 3 + 2];
            double vl = Math.max(1e-6, Math.sqrt(vx * vx + vy * vy + vz * vz));
            float ndv = (float) Math.abs((nx * vx + ny * vy + nz * vz) / vl);
            float fres = (float) Math.pow(1 - Math.min(1f, ndv), 2.0);
            float ndl = Math.max(0f, (float) (nx * LIGHT.x + ny * LIGHT.y + nz * LIGHT.z));
            float w = g.ice[v];
            float shadeV = 0.86f + 0.3f * ndl;
            float facet = 1f + facetVariance * (((v * 2654435761L) >>> 9 & 255) / 255f - 0.5f);
            for (int k = 0; k < 3; k++) {
                float water = WATER_RGB[k] * shadeV;
                float ice = iceTone(k, ndl) * facet;
                float col = water * (1 - w) + ice * w;
                g.c[v * 4 + k] = Math.min(1f, col * (1 - 0.35f * fres) + 0.35f * fres * 0.92f);
            }
            float a = alphaWater * (1 - w) + alphaIce * w;
            g.c[v * 4 + 3] = Math.min(1f, (a + (1f - a) * fres * 0.65f)) * fade;
        }
    }

    /**
     * Draws the grid back faces first, then front faces (so the far wall shows through the near one), once with the
     * water texture (alpha scaled by 1 - ice) and once with the ice texture (scaled by ice).
     */
    private static void draw(Grid g, PoseStack pose, MultiBufferSource buffers, int light, Vec3 cam, float uvCols, float uvRows,
                             boolean ice) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite sp = sprite(ice ? WHITE : WATER_STILL); // frozen: flat pale colour, no dark ice texture
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(InventoryMenu.BLOCK_ATLAS));
        float[] fn = new float[3];
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < g.rows - 1; i++) {
                for (int j = 0; j < g.cols; j++) {
                    int[] q = {g.idx(i, j), g.idx(i, j + 1), g.idx(i + 1, j + 1), g.idx(i + 1, j)};
                    float wsum = 0;
                    for (int k : q) wsum += g.ice[k];
                    float wq = ice ? wsum / 4f : 1f - wsum / 4f;
                    if (wq < 0.02f) continue;
                    float cx = 0, cy = 0, cz = 0, nx = 0, ny = 0, nz = 0;
                    for (int k : q) {
                        cx += g.p[k * 3] * 0.25f; cy += g.p[k * 3 + 1] * 0.25f; cz += g.p[k * 3 + 2] * 0.25f;
                        nx += g.n[k * 3]; ny += g.n[k * 3 + 1]; nz += g.n[k * 3 + 2];
                    }
                    if (g.flat) { nx = g.n[q[0] * 3]; ny = g.n[q[0] * 3 + 1]; nz = g.n[q[0] * 3 + 2]; }
                    boolean front = nx * (cam.x - cx) + ny * (cam.y - cy) + nz * (cam.z - cz) > 0;
                    if (front != (pass == 1)) continue;
                    float sgn = front ? 1f : -1f;
                    float u0 = (float) j / g.cols * uvCols, v0 = (float) i / (g.rows - 1) * uvRows;
                    float du = uvCols / g.cols, dv = uvRows / (g.rows - 1);
                    u0 -= (float) Math.floor(u0);
                    v0 -= (float) Math.floor(v0);
                    float[] us = {u0, u0 + du, u0 + du, u0}, vs = {v0, v0, v0 + dv, v0 + dv};
                    for (int k = 0; k < 4; k++) {
                        int v = q[k];
                        float a = g.c[v * 4 + 3] * wq * (front ? 1f : 0.7f);
                        float gx = g.flat ? nx : g.n[v * 3], gy = g.flat ? ny : g.n[v * 3 + 1], gz = g.flat ? nz : g.n[v * 3 + 2];
                        float l = (float) Math.sqrt(gx * gx + gy * gy + gz * gz);
                        if (l < 1e-6f) l = 1;
                        vc.vertex(m, g.p[v * 3], g.p[v * 3 + 1], g.p[v * 3 + 2])
                                .color(g.c[v * 4], g.c[v * 4 + 1], g.c[v * 4 + 2], a)
                                .uv(sp.getU(Math.min(1f, us[k]) * 16), sp.getV(Math.min(1f, vs[k]) * 16))
                                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(ice ? 0xF000F0 : light) // frozen shell glows pale, never grey
                                .normal(nm, sgn * gx / l, sgn * gy / l, sgn * gz / l).endVertex();
                    }
                }
            }
        }
    }

    /**
     * The additive shine: a cool fresnel rim and a specular glint on every front-facing quad, plus {@code band} (0..1)
     * of white-blue light where the freezing edge is (per vertex, from {@code glow}).
     */
    private static void shine(Grid g, PoseStack pose, MultiBufferSource buffers, Vec3 cam, float[] glow, float rim, float spec,
                              float fade) {
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite white = sprite(WHITE);
        float u = white.getU(8), vv = white.getV(8);
        VertexConsumer vc = buffers.getBuffer(RenderType.eyes(InventoryMenu.BLOCK_ATLAS));
        for (int i = 0; i < g.rows - 1; i++) {
            for (int j = 0; j < g.cols; j++) {
                int[] q = {g.idx(i, j), g.idx(i, j + 1), g.idx(i + 1, j + 1), g.idx(i + 1, j)};
                float cx = 0, cy = 0, cz = 0, nx = 0, ny = 0, nz = 0, gl = 0;
                for (int k : q) {
                    cx += g.p[k * 3] * 0.25f; cy += g.p[k * 3 + 1] * 0.25f; cz += g.p[k * 3 + 2] * 0.25f;
                    nx += g.n[k * 3]; ny += g.n[k * 3 + 1]; nz += g.n[k * 3 + 2];
                    gl += glow[k] * 0.25f;
                }
                if (g.flat) { nx = g.n[q[0] * 3]; ny = g.n[q[0] * 3 + 1]; nz = g.n[q[0] * 3 + 2]; }
                if (nx * (cam.x - cx) + ny * (cam.y - cy) + nz * (cam.z - cz) <= 0) continue;
                for (int k = 0; k < 4; k++) {
                    int v = q[k];
                    float gx = g.n[v * 3], gy = g.n[v * 3 + 1], gz = g.n[v * 3 + 2];
                    if (g.flat) { gx = g.n[q[0] * 3]; gy = g.n[q[0] * 3 + 1]; gz = g.n[q[0] * 3 + 2]; }
                    double vx = cam.x - g.p[v * 3], vy = cam.y - g.p[v * 3 + 1], vz = cam.z - g.p[v * 3 + 2];
                    double vl = Math.max(1e-6, Math.sqrt(vx * vx + vy * vy + vz * vz));
                    vx /= vl; vy /= vl; vz /= vl;
                    double ndv = Math.abs(gx * vx + gy * vy + gz * vz);
                    double f = Math.pow(1 - Math.min(1, ndv), 2.2);
                    double hx = vx + LIGHT.x, hy = vy + LIGHT.y, hz = vz + LIGHT.z;
                    double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
                    double ndh = hl < 1e-6 ? 0 : (gx * hx + gy * hy + gz * hz) / hl;
                    float s = (float) (spec * Math.pow(Math.max(0, ndh), 24));
                    float c = (float) (rim * f);
                    float gg = glow[v] * 0.9f;
                    vc.vertex(m, g.p[v * 3], g.p[v * 3 + 1], g.p[v * 3 + 2])
                            .color(Math.min(1f, (0.3f * c + s + gg * 0.75f) * fade), Math.min(1f, (0.62f * c + s + gg * 0.95f) * fade),
                                    Math.min(1f, (c + s + gg) * fade), 1f)
                            .uv(u, vv).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                            .normal(nm, gx, gy, gz).endVertex();
                }
            }
        }
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(IceShellConstruct e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light0) {
        float t = e.tickCount + partial;
        float fade = Math.max(0f, Math.min(1f, (e.totalTicks() - t) / IceShellConstruct.FADE_TICKS));
        if (fade <= 0f) return;
        Vec3 cam = this.entityRenderDispatcher.camera.getPosition().subtract(e.getPosition(partial));
        int light = LightTexture.pack(Math.max(LightTexture.block(light0), 10), Math.max(LightTexture.sky(light0), 10));
        if (e.kind() == IceShellConstruct.Kind.DOME) renderDome(e, t, fade, cam, pose, buffers, light);
        else renderEncase(e, t, fade, cam, pose, buffers, light);
    }

    /** Water envelope rising and closing, then the freeze climbing it into smooth ice. */
    private void renderDome(IceShellConstruct e, float t, float fade, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                            int light) {
        float rx = e.shellRadius(), ry = e.shellHeight();
        int water = e.waterTicks(), rise = e.riseTicks();
        // The envelope closes over the target in the first 60% of the water time.
        float up = smooth(t / Math.max(1f, water * 0.6f));
        float frozen = Math.max(0f, Math.min(1f, (t - water) / rise));
        float yClip = ry * up;
        // Open at the top while rising (an unfinished envelope), a closed dome afterwards.
        float thetaMax = (float) Math.asin(Math.min(1f, yClip / ry));
        int rows = 28, cols = 72;
        Grid g = new Grid(rows, cols, false);
        float frontY = ry * (frozen * 1.12f);
        float[] glow = new float[rows * cols];
        float[] frost = new float[rows * cols];
        float flash = t >= water ? Math.max(0f, 1f - (t - water) / 5f) : 0f;
        for (int i = 0; i < rows; i++) {
            float th = thetaMax * i / (rows - 1);
            for (int j = 0; j < cols; j++) {
                float ph = (float) (j * 2 * Math.PI / cols);
                float wob = t < water + rise ? 1f + 0.018f * (float) Math.sin(t * 0.6 + th * 5 + ph * 3) * (1f - frozen) : 1f;
                float rr = rx * wob * (0.82f + 0.18f * up);
                int v = i * cols + j;
                g.p[v * 3] = (float) (rr * Math.cos(th) * Math.cos(ph));
                g.p[v * 3 + 1] = (float) (ry * wob * Math.sin(th) * (0.9f + 0.1f * up));
                g.p[v * 3 + 2] = (float) (rr * Math.cos(th) * Math.sin(ph));
                float y = g.p[v * 3 + 1];
                float nx = g.p[v * 3] / (rr * rr), ny = y / (ry * ry), nz = g.p[v * 3 + 2] / (rr * rr);
                float nl = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                g.n[v * 3] = nx / nl;
                g.n[v * 3 + 1] = ny / nl;
                g.n[v * 3 + 2] = nz / nl;
                float w = frozen <= 0f ? 0f : smooth((frontY - y) / 0.9f);
                g.ice[v] = w;
                float edge = Math.max(0f, 1f - Math.abs(y - frontY) / 0.55f);
                // frost streaks running up the dome and a bright band at its foot: the frozen look
                float line = Math.abs((float) Math.sin(ph * 7 + th * 4.0 + 1.3 * Math.sin(ph * 3)));
                float streak = (1f - smooth(line / 0.16f)) * (0.35f + 0.65f * Math.min(1f, th * 1.4f));
                float foot = Math.max(0f, 1f - y / 0.45f);
                glow[v] = (frozen > 0f && frozen < 1f ? edge * 0.55f : 0f) + flash * 0.55f * w
                        + w * (streak * 0.45f + foot * 0.5f);
                g.c[v * 4 + 3] = 0f;
                frost[v] = w * Math.max(streak * 0.9f, foot);
            }
        }
        shade(g, cam, 0.50f, 0.76f, fade, 0f);
        for (int v = 0; v < rows * cols; v++) { // frost streaks and the foot band are denser, whiter ice
            g.c[v * 4 + 3] = Math.min(1f, g.c[v * 4 + 3] + frost[v] * 0.5f * fade);
            for (int k = 0; k < 3; k++) g.c[v * 4 + k] = Math.min(1f, g.c[v * 4 + k] + frost[v] * 0.25f);
        }
        draw(g, pose, buffers, light, cam, 7f, 3f, false);
        draw(g, pose, buffers, light, cam, 6f, 2.5f, true);
        shine(g, pose, buffers, cam, glow, 0.85f, 0.7f, fade);
    }

    /**
     * The ice-spike prison: a sheaf of tall tapered needles ({@link IceNeedleRules}) standing round the body and leaning
     * out, taller than the head, with a low ice collar at the feet. Opaque white-blue, faces shaded between the show's
     * face colour and line colour. Every needle grows from the floor in the first ticks.
     */
    private void renderEncase(IceShellConstruct e, float t, float fade, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                              int light) {
        double halfWidth = Math.max(0.2, e.shellRadius() - 0.34), bodyHeight = Math.max(0.8, e.shellHeight() - 0.2);
        java.util.List<IceNeedleRules.Needle> needles = IceNeedleRules.needles(halfWidth, bodyHeight);
        float alpha = IceNeedleRules.ALPHA * fade;
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f nm = last.normal();
        TextureAtlasSprite sp = sprite(WHITE);
        float u = sp.getU(8), v = sp.getV(8);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS));
        // the collar: a low frosted ring that closes the gaps at the feet
        double collar = Math.min(1.0, IceNeedleRules.growth(needles.get(0), t, IcePrisonRules.ENCASE_RISE_TICKS));
        if (collar > 0.02) {
            int sides = 10;
            double r0 = halfWidth + 0.34, r1 = halfWidth + 0.14, hh = 0.26 * collar;
            for (int k = 0; k < sides; k++) {
                double a0 = k * 2 * Math.PI / sides, a1 = (k + 1) * 2 * Math.PI / sides;
                double[][] q = {{r0 * Math.cos(a0), 0, r0 * Math.sin(a0)}, {r0 * Math.cos(a1), 0, r0 * Math.sin(a1)},
                        {r1 * Math.cos(a1), hh, r1 * Math.sin(a1)}, {r1 * Math.cos(a0), hh, r1 * Math.sin(a0)}};
                double am = (a0 + a1) * 0.5;
                needleFace(vc, m, nm, q, new double[] {Math.cos(am), 0.5, Math.sin(am)}, alpha, u, v);
            }
        }
        for (int i = 0; i < needles.size(); i++) {
            IceNeedleRules.Needle n = needles.get(i);
            double g = IceNeedleRules.growth(n, t, IcePrisonRules.ENCASE_RISE_TICKS);
            if (g < 0.02) continue;
            double h = n.height() * g;
            double ca = Math.cos(n.azimuth()), sa = Math.sin(n.azimuth());
            double lean = Math.tan(Math.toRadians(n.leanDeg()));
            double hw = n.width() * 0.5;
            double[][] base = new double[4][];
            double[] sx = {-1, 1, 1, -1}, sr = {-1, -1, 1, 1};
            for (int k = 0; k < 4; k++) {
                // corners of the square base: along the radial (r) and tangent (-sa, ca) directions
                double rr = n.baseRadius() + sr[k] * hw, tt = sx[k] * hw;
                base[k] = new double[] {ca * rr - sa * tt, 0, sa * rr + ca * tt};
            }
            double tipR = n.baseRadius() + h * lean;
            double[] tip = {ca * tipR, h, sa * tipR};
            for (int k = 0; k < 4; k++) {
                double[] p0 = base[k], p1 = base[(k + 1) % 4];
                double[][] q = {p0, p1, tip, tip};
                double[] out = {(p0[0] + p1[0]) * 0.5 - ca * n.baseRadius(), 0.15, (p0[2] + p1[2]) * 0.5 - sa * n.baseRadius()};
                needleFace(vc, m, nm, q, out, alpha, u, v);
            }
        }
    }

    private static final float SPRITE_GAIN = 1.22f;
    private static final Vec3 NEEDLE_LIGHT = new Vec3(0.4, 0.8, 0.35).normalize();

    /** One lit quad of the needle sheaf, its normal flipped to face {@code outHint}; colour from the face / line pair. */
    private static void needleFace(VertexConsumer vc, Matrix4f m, Matrix3f nm, double[][] q, double[] outHint, float alpha,
                                   float u, float v) {
        double ux = q[1][0] - q[0][0], uy = q[1][1] - q[0][1], uz = q[1][2] - q[0][2];
        double wx = q[2][0] - q[0][0], wy = q[2][1] - q[0][1], wz = q[2][2] - q[0][2];
        double nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9) return;
        nx /= len; ny /= len; nz /= len;
        if (nx * outHint[0] + ny * outHint[1] + nz * outHint[2] < 0) { nx = -nx; ny = -ny; nz = -nz; }
        double l = 0.5 + 0.5 * (nx * NEEDLE_LIGHT.x + ny * NEEDLE_LIGHT.y + nz * NEEDLE_LIGHT.z);
        float k = 0.3f + 0.7f * smooth((float) ((l - 0.2) / 0.55));
        int face = IceNeedleRules.FACE_RGB, line = IceNeedleRules.LINE_RGB;
        // the white-concrete sprite is itself about 0.82 bright: lift the colours so the faces land on the target values
        float r = Math.min(1f, SPRITE_GAIN * mix(line >> 16 & 255, face >> 16 & 255, k)),
                g = Math.min(1f, SPRITE_GAIN * mix(line >> 8 & 255, face >> 8 & 255, k)),
                b = Math.min(1f, SPRITE_GAIN * mix(line & 255, face & 255, k));
        for (double[] p : q) {
            vc.vertex(m, (float) p[0], (float) p[1], (float) p[2]).color(r, g, b, alpha).uv(u, v)
                    .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0)
                    .normal(nm, (float) nx, (float) ny, (float) nz).endVertex();
        }
    }

    private static float mix(int a, int b, float k) { return (a + (b - a) * k) / 255f; }
}
