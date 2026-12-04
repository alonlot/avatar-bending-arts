package com.avatarbending.client.vfx;

import com.avatarbending.primitive.vfx.MeshSink;
import com.avatarbending.primitive.vfx.View;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The frame's VFX geometry, batched by texture and {@link Style}, drawn once per frame after the
 * particles: first into the main target, then (when the glow chain runs) again into the glow
 * buffer, brightness-weighted, so the bloom only ever sees the mod's own emissive effects.
 *
 * <p>Producers (construct renderers, one-shot meshes, ribbons, decals, particle glows) call
 * {@link #sink} during the frame and write WORLD coordinates; the sink subtracts the camera
 * position in double precision and stores camera-relative floats, so geometry far from the origin
 * does not jitter. Client render thread only.
 */
public final class VfxDrawQueue {

    /**
     * How a batch blends and glows. All styles output premultiplied colour from the vfx_mesh
     * shader (blend ONE, ONE_MINUS_SRC_ALPHA); {@code opacity} decides how much the shape covers
     * what is behind it (0 = pure light), {@code hotCore} how strongly the brightest band turns
     * white, {@code glow} its weight in the bloom buffer (0 = never blooms).
     */
    public enum Style {
        /** A flat mark on a block: covers, never glows. Drawn first, polygon-offset. */
        DECAL(1.0f, 0.0f, 0.0f, true, true),
        /** A cel-shaped body: holds its silhouette against a bright sky and glows. */
        BODY(0.55f, 1.0f, 0.4f, true, false),
        /** Softer body for smoke-like or wide layers. */
        SOFT(0.25f, 0.6f, 0.25f, true, false),
        /** Water: covers what is behind it, keeps its own colour (no white-hot band) and never blooms. */
        LIQUID(0.92f, 0.0f, 0.0f, true, false),
        /** Pure light: additive, blooms fully. */
        GLOW(0.0f, 1.0f, 0.55f, true, false),
        /** Only into the bloom buffer (extra halo around a hot core); invisible without bloom. */
        GLOW_ONLY(0.0f, 1.0f, 0.5f, false, false),
        /** Moving air (AirLook): mostly painted over the scene so a pale band still reads against a
         *  bright sky or a pale floor, never white-hot, almost no bloom (air is not light). */
        WIND(0.72f, 0.0f, 0.05f, true, false),
        /** Fainter wind layers (inner shells, ghosts, puffs). */
        WIND_SOFT(0.45f, 0.0f, 0.03f, true, false),
        /** Flat fire (ramps with {@code VfxRamp.flat()}): a cel shape in the ramp's own tones, opaque, hard edged,
         *  no white-hot band, only a faint bloom. */
        FLAT(0.97f, 0.0f, 0.08f, true, false);

        final float opacity, hotCore, glow;
        final boolean main;
        final boolean polygonOffset;

        Style(float opacity, float hotCore, float glow, boolean main, boolean polygonOffset) {
            this.opacity = opacity;
            this.hotCore = hotCore;
            this.glow = glow;
            this.main = main;
            this.polygonOffset = polygonOffset;
        }
    }

    private record Key(ResourceLocation texture, Style style) {}

    /** One batch: camera-relative x, y, z, r, g, b, a, u, v per vertex. */
    private static final class Batch implements MeshSink {
        final Key key;
        float[] data = new float[9 * 256];
        int size;
        double camX, camY, camZ;

        Batch(Key key) { this.key = key; }

        @Override
        public void vertex(double x, double y, double z, float u, float v, float r, float g, float b, float a) {
            if (queuedVertices >= MAX_VERTICES_PER_FRAME) {
                OVERFLOW.vertex(x, y, z, u, v, r, g, b, a);
                return;
            }
            queuedVertices++;
            if (size + 9 > data.length) data = java.util.Arrays.copyOf(data, data.length * 2);
            float[] d = data;
            int i = size;
            d[i] = (float) (x - camX);
            d[i + 1] = (float) (y - camY);
            d[i + 2] = (float) (z - camZ);
            // Clamped: the vertex colour is stored as bytes, and a value above 1 would wrap around
            // (an intensity-boosted alpha of 1.6 would come out as 0.6).
            d[i + 3] = clamp01(r);
            d[i + 4] = clamp01(g);
            d[i + 5] = clamp01(b);
            d[i + 6] = clamp01(a);
            d[i + 7] = u;
            d[i + 8] = v;
            size = i + 9;
        }
    }

    private static float clamp01(float f) {
        return f < 0f ? 0f : (f > 1f ? 1f : f);
    }

    private static final Map<Key, Batch> BATCHES = new HashMap<>();
    private static final List<Batch> ORDER = new ArrayList<>();
    private static final Comparator<Batch> BY_STYLE = Comparator.comparingInt(b -> b.key.style.ordinal());
    /** Hard cap on queued vertices per frame: a runaway producer degrades, never stalls the GPU. */
    public static final int MAX_VERTICES_PER_FRAME = 200_000;
    private static int queuedVertices;
    private static boolean overflowReported;

    private static boolean flatScope;

    /** While true (set by the painters around a flat ramp's geometry), BODY/SOFT/GLOW layers are drawn FLAT. */
    public static void flatScope(boolean on) { flatScope = on; }

    private VfxDrawQueue() {}

    /** A sink for geometry with {@code texture} drawn in {@code style}; reuse it for the whole frame. */
    public static MeshSink sink(ResourceLocation texture, Style style) {
        if (flatScope && (style == Style.BODY || style == Style.SOFT || style == Style.GLOW)) {
            // A flat ramp is a cel shape: a soft halo texture would be a plain disc, so it only feeds the bloom.
            style = texture == VfxTextures.GLOW ? Style.GLOW_ONLY : Style.FLAT;
        }
        Key key = new Key(texture, style);
        Batch batch = BATCHES.get(key);
        if (batch == null) {
            batch = new Batch(key);
            BATCHES.put(key, batch);
        }
        if (!ORDER.contains(batch)) {
            ORDER.add(batch);
            Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
            batch.camX = cam.x;
            batch.camY = cam.y;
            batch.camZ = cam.z;
        }
        return batch;
    }

    private static final MeshSink OVERFLOW = (x, y, z, u, v, r, g, b, a) -> {
        if (!overflowReported) {
            overflowReported = true;
            com.avatarbending.AvatarBending.LOGGER.warn("VFX draw queue over {} vertices in one frame; dropping the rest",
                    MAX_VERTICES_PER_FRAME);
        }
    };

    private static View cachedView;

    /** The viewer for this frame, in WORLD coordinates (camera position plus screen axes). */
    public static View view() {
        if (cachedView != null) return cachedView;
        Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vec3 p = camera.getPosition();
        Vector3f left = camera.getLeftVector();
        Vector3f up = camera.getUpVector();
        cachedView = new View(p.x, p.y, p.z, -left.x(), -left.y(), -left.z(), up.x(), up.y(), up.z());
        return cachedView;
    }

    /**
     * A soft glow sprite for the bloom buffer only (emissive particles call this from their render):
     * a no-op when the glow chain is off, so it costs nothing at Low.
     */
    public static void glowSprite(double x, double y, double z, double half, float r, float g, float b, float a) {
        if (a <= 0.01f || !GlowPipeline.active()) return;
        com.avatarbending.primitive.vfx.Billboards.quad(sink(VfxTextures.GLOW, Style.GLOW_ONLY), view(), x, y, z, half, 0,
                0f, 0f, 1f, 1f, r, g, b, a);
    }

    public static boolean isEmpty() {
        return ORDER.isEmpty();
    }

    /**
     * Draws everything queued this frame and clears the queue. {@code viewMatrix} is the level
     * stage's pose (camera rotation); vertices are camera-relative.
     */
    public static void flush(Matrix4f viewMatrix) {
        if (ORDER.isEmpty()) {
            cachedView = null;
            return;
        }
        try {
            ORDER.sort(BY_STYLE);
            Matrix4f proj = RenderSystem.getProjectionMatrix();
            ShaderInstance custom = VfxShaders.mesh();
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(515); // GL_LEQUAL
            RenderSystem.depthMask(false);
            RenderSystem.disableCull();
            for (Batch b : ORDER) {
                if (b.size == 0 || !b.key.style.main) continue;
                draw(b, custom, viewMatrix, proj, false);
            }
            if (GlowPipeline.beginGlowPass()) {
                try {
                    for (Batch b : ORDER) {
                        if (b.size == 0 || b.key.style.glow <= 0f) continue;
                        draw(b, custom, viewMatrix, proj, true);
                    }
                } finally {
                    GlowPipeline.endGlowPass();
                }
            }
        } finally {
            RenderSystem.depthMask(true);
            RenderSystem.enableCull();
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disablePolygonOffset();
            GlowPipeline.resetBlendTracking();
            for (Batch b : ORDER) b.size = 0;
            ORDER.clear();
            queuedVertices = 0;
            cachedView = null;
        }
    }

    /** Drops everything queued (level change). */
    public static void clear() {
        for (Batch b : ORDER) b.size = 0;
        ORDER.clear();
        queuedVertices = 0;
        cachedView = null;
    }

    private static void draw(Batch b, ShaderInstance custom, Matrix4f view, Matrix4f proj, boolean glowPass) {
        Style style = b.key.style;
        BufferBuilder builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR_TEX);
        float[] d = b.data;
        for (int i = 0; i < b.size; i += 9) {
            builder.vertex(d[i], d[i + 1], d[i + 2]).color(d[i + 3], d[i + 4], d[i + 5], d[i + 6])
                    .uv(d[i + 7], d[i + 8]).endVertex();
        }
        BufferBuilder.RenderedBuffer rendered = builder.end();

        RenderSystem.setShaderTexture(0, b.key.texture);
        if (style.polygonOffset) {
            RenderSystem.enablePolygonOffset();
            RenderSystem.polygonOffset(-1.0f, -10.0f);
        } else {
            RenderSystem.disablePolygonOffset();
        }
        if (custom != null) {
            custom.setSampler("Sampler0", RenderSystem.getShaderTexture(0));
            if (custom.MODEL_VIEW_MATRIX != null) custom.MODEL_VIEW_MATRIX.set(view);
            if (custom.PROJECTION_MATRIX != null) custom.PROJECTION_MATRIX.set(proj);
            if (custom.COLOR_MODULATOR != null) custom.COLOR_MODULATOR.set(1f, 1f, 1f, 1f);
            if (custom.FOG_START != null) custom.FOG_START.set(RenderSystem.getShaderFogStart());
            if (custom.FOG_END != null) custom.FOG_END.set(RenderSystem.getShaderFogEnd());
            if (custom.FOG_SHAPE != null) custom.FOG_SHAPE.set(RenderSystem.getShaderFogShape().getIndex());
            set(custom, "Opacity", glowPass ? 0f : style.opacity);
            set(custom, "HotCore", style.hotCore);
            set(custom, "Emission", glowPass ? style.glow : 1f);
            set(custom, "Flat", style == Style.FLAT && !glowPass ? 1f : 0f);
            custom.apply();
            RenderSystem.enableBlend();
            if (glowPass) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
            } else {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            }
            BufferUploader.draw(rendered);
            custom.clear();
        } else {
            // Fallback without the mod shader: vanilla textured colour, additive (or plain alpha for decals).
            RenderSystem.setShader(GameRenderer::getPositionColorTexShader);
            ShaderInstance vanilla = RenderSystem.getShader();
            if (vanilla == null) {
                rendered.release();
                return;
            }
            vanilla.setSampler("Sampler0", RenderSystem.getShaderTexture(0));
            if (vanilla.MODEL_VIEW_MATRIX != null) vanilla.MODEL_VIEW_MATRIX.set(view);
            if (vanilla.PROJECTION_MATRIX != null) vanilla.PROJECTION_MATRIX.set(proj);
            if (vanilla.COLOR_MODULATOR != null) vanilla.COLOR_MODULATOR.set(1f, 1f, 1f, 1f);
            vanilla.apply();
            RenderSystem.enableBlend();
            if (style == Style.DECAL || style == Style.LIQUID) {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            } else {
                RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            }
            BufferUploader.draw(rendered);
            vanilla.clear();
        }
    }

    private static void set(ShaderInstance shader, String name, float value) {
        var u = shader.getUniform(name);
        if (u != null) u.set(value);
    }
}
