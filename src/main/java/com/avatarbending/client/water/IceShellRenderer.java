package com.avatarbending.client.water;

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
 *   <li><b>Encasement</b>: a fitted, faceted ice shell (an octagonal, slightly twisting column rounded over the head,
 *       flaring at the feet) climbs the body from feet to head, with a crown of ice crystals at its rising edge and
 *       crystals standing off the finished shell.</li>
 * </ul>
 */
public class IceShellRenderer extends EntityRenderer<IceShellConstruct> {
    private static final ResourceLocation WATER_STILL = new ResourceLocation("minecraft", "block/water_still");
    private static final ResourceLocation ICE = new ResourceLocation("minecraft", "block/ice");
    private static final ResourceLocation WHITE = new ResourceLocation("minecraft", "block/white_concrete");
    private static final Vec3 LIGHT = new Vec3(0.35, 1.0, 0.3).normalize();

    private static final float[] WATER_RGB = {0.16f, 0.46f, 1.0f};
    private static final float[] ICE_RGB = {0.62f, 0.9f, 1.0f};

    private static final WaterMeshes.Mesh[] CROWN = {
            WaterMeshes.crystal(71, 5, 1.0f, 0.15f, 0.2f, 0.2f), WaterMeshes.crystal(72, 5, 1.0f, 0.15f, 0.17f, 0.17f),
            WaterMeshes.crystal(73, 4, 1.0f, 0.15f, 0.22f, 0.22f)};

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

    /** A fitted faceted ice shell climbing the body from the feet, a crown of crystals riding its edge. */
    private void renderEncase(IceShellConstruct e, float t, float fade, Vec3 cam, PoseStack pose, MultiBufferSource buffers,
                              int light) {
        float rx = e.shellRadius(), ry = e.shellHeight();
        float prog = Math.max(0f, Math.min(1f, t / e.riseTicks()));
        float yf = ry * smooth(prog);
        if (yf < 0.05f) return;
        int rows = 20, cols = 8;
        Grid g = new Grid(rows, cols, true);
        float[] glow = new float[rows * cols];
        float done = Math.max(0f, Math.min(1f, (t - e.riseTicks()) / 5f));
        float flash = prog >= 1f ? Math.max(0f, 1f - (t - e.riseTicks()) / 7f) : 0f;
        for (int i = 0; i < rows; i++) {
            float y = yf * i / (rows - 1);
            float r = profile(y, rx, ry);
            // The rim of the open top is ragged and narrower than the body until it closes.
            if (i == rows - 1 && prog < 1f) r *= 0.82f;
            for (int j = 0; j < cols; j++) {
                float ph = (float) (j * 2 * Math.PI / cols + y * 0.9 + 0.39);
                int v = i * cols + j;
                g.p[v * 3] = (float) (r * Math.cos(ph));
                g.p[v * 3 + 1] = y;
                g.p[v * 3 + 2] = (float) (r * Math.sin(ph));
                g.ice[v] = 1f;
                float edge = Math.max(0f, 1f - Math.abs(y - yf) / 0.35f);
                glow[v] = (prog < 1f ? edge * 0.8f : 0f) + flash * 0.7f;
            }
        }
        // Flat facet normals, pointing out from the axis.
        for (int i = 0; i < rows - 1; i++) {
            for (int j = 0; j < cols; j++) {
                int a = i * cols + j, b = i * cols + (j + 1) % cols, c = (i + 1) * cols + j;
                float ux = g.p[b * 3] - g.p[a * 3], uy = g.p[b * 3 + 1] - g.p[a * 3 + 1], uz = g.p[b * 3 + 2] - g.p[a * 3 + 2];
                float wx = g.p[c * 3] - g.p[a * 3], wy = g.p[c * 3 + 1] - g.p[a * 3 + 1], wz = g.p[c * 3 + 2] - g.p[a * 3 + 2];
                float nx = uy * wz - uz * wy, ny = uz * wx - ux * wz, nz = ux * wy - uy * wx;
                float mx = g.p[a * 3] + g.p[b * 3], mz = g.p[a * 3 + 2] + g.p[b * 3 + 2];
                if (nx * mx + nz * mz < 0) { nx = -nx; ny = -ny; nz = -nz; }
                float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (len < 1e-8f) { nx = 0; ny = 1; nz = 0; len = 1; }
                // every vertex of the flat grid keeps the normal of the facet it starts; the draw reads the first
                g.n[a * 3] = nx / len;
                g.n[a * 3 + 1] = ny / len;
                g.n[a * 3 + 2] = nz / len;
            }
        }
        for (int j = 0; j < cols; j++) { // last row: copy the row below
            int a = (rows - 1) * cols + j, b = (rows - 2) * cols + j;
            g.n[a * 3] = g.n[b * 3]; g.n[a * 3 + 1] = g.n[b * 3 + 1]; g.n[a * 3 + 2] = g.n[b * 3 + 2];
        }
        shadeFacets(g, cam, fade);
        draw(g, pose, buffers, light, cam, 3f, 3f, true);
        shine(g, pose, buffers, cam, glow, 1.0f, 1.0f, fade);
        crystals(e, t, prog, yf, rx, ry, fade, cam, pose, buffers, light);
    }

    /** Facet shading: each facet its own value, so the shell reads cut like crystal. */
    private static void shadeFacets(Grid g, Vec3 cam, float fade) {
        for (int i = 0; i < g.rows; i++) {
            for (int j = 0; j < g.cols; j++) {
                int v = i * g.cols + j;
                int own = Math.min(i, g.rows - 2) * g.cols + j;
                float nx = g.n[own * 3], ny = g.n[own * 3 + 1], nz = g.n[own * 3 + 2];
                float ndl = Math.max(0f, (float) (nx * LIGHT.x + ny * LIGHT.y + nz * LIGHT.z));
                long h = (own * 2654435761L) >>> 7 & 255;
                float facet = 0.82f + 0.36f * (h / 255f);
                g.c[v * 4] = Math.min(1f, iceTone(0, ndl) * facet);
                g.c[v * 4 + 1] = Math.min(1f, iceTone(1, ndl) * facet);
                g.c[v * 4 + 2] = Math.min(1f, iceTone(2, ndl) * facet);
                g.c[v * 4 + 3] = 0.8f * fade;
            }
        }
    }

    /** Radius of the body-hugging shell at height {@code y}: a frost flare at the feet, a crystalline swell, a rounded top. */
    private static float profile(float y, float rx, float ry) {
        float r = rx * (1f + 0.07f * (float) Math.sin(y * 6.5));
        if (y < 0.35f) {
            float k = 1f - y / 0.35f;
            r += rx * 0.4f * k * k;
        }
        float capStart = ry - rx * 1.0f;
        if (y > capStart) {
            float u = (y - capStart) / (rx * 1.0f);
            r *= (float) Math.sqrt(Math.max(0f, 1f - u * u));
        }
        return r;
    }

    /** A ring of crystals leaning out at the rising edge, and a few left standing off the finished shell. */
    private void crystals(IceShellConstruct e, float t, float prog, float yf, float rx, float ry, float fade, Vec3 cam,
                          PoseStack pose, MultiBufferSource buffers, int light) {
        if (fade < 0.5f) return;
        float scale = 0.45f + 0.1f * ry;
        if (prog < 1f) {
            for (int k = 0; k < 6; k++) {
                double a = k * Math.PI / 3 + yf * 0.9 + 0.2;
                Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
                Vec3 at = out.scale(profile(yf, rx, ry) * 0.95).add(0, yf, 0);
                WaterBodyRenderer.ice(pose, buffers, light, at.add(out.scale(0.08)), CROWN[k % 3], scale * (0.7f + 0.15f * (k % 3)),
                        out.scale(0.7).add(0, 0.8, 0), k * 0.9f, cam);
            }
        }
        float grow = smooth((t - e.riseTicks() * 0.4f) / 6f);
        if (grow <= 0f) return;
        for (int k = 0; k < 7; k++) {
            float y = ry * (0.16f + 0.78f * ((k * 0.382f) % 1f));
            if (y > yf) continue;
            double a = k * 2.399 + 0.5;
            Vec3 out = new Vec3(Math.cos(a), 0, Math.sin(a));
            Vec3 at = out.scale(profile(y, rx, ry) * 0.92).add(0, y, 0);
            WaterBodyRenderer.ice(pose, buffers, light, at, CROWN[k % 3], scale * 0.85f * grow,
                    out.scale(1.0).add(0, 0.35 + 0.3 * (k % 2), 0), k * 1.3f, cam);
        }
    }
}
