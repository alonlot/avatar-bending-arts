package com.avatarbending.client.vfx;

import com.avatarbending.AvatarBending;
import com.avatarbending.primitive.VfxQuality;
import com.avatarbending.primitive.vfx.BloomMath;
import com.avatarbending.vfx.VfxConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;

/**
 * True bloom for the mod's emissive effects, plus a real heat-haze distortion (VFX engine
 * upgrade; replaces the old full-screen sine wobble).
 *
 * <ol>
 *   <li><b>Glow buffer.</b> {@link VfxDrawQueue} draws every emissive mesh, ribbon and particle
 *       glow a second time into a full-size colour target that shares the MAIN depth texture
 *       (attached, not copied), so walls and entities still hide the glow and nothing else in the
 *       scene - least of all the bright sky - ever enters the chain.</li>
 *   <li><b>Bright pass + downsample</b> into the first level (1/2 or 1/4 size), soft knee.</li>
 *   <li><b>Separable gaussian</b> (9 taps in 5 reads, {@link BloomMath}) on each level, each level
 *       downsampled from the previous one: 1/2, 1/4, 1/8 (1/16 on Ultra).</li>
 *   <li><b>Heat haze</b> (High and up, only while something hot is near and in view): the scene is
 *       copied and re-drawn with a rising noise offset masked by the blurred glow, so the air
 *       shimmers around the flames only.</li>
 *   <li><b>Composite</b>: the levels are added onto the main target.</li>
 * </ol>
 *
 * <p>Quality: {@link VfxQuality#bloomLevels()} levels starting at {@link VfxQuality#bloomFirstLevel()};
 * Low has none. Stands down with Iris/Oculus. Any GL or shader failure - a missing shader, an
 * incomplete framebuffer (software GL that refuses the shared depth attachment), an exception -
 * disables the chain for the session with ONE error line; the effects still draw, unbloomed.
 */
public final class GlowPipeline {

    private static final int GL_FRAMEBUFFER = 36160;
    private static final int GL_READ_FRAMEBUFFER = 36008;
    private static final int GL_DRAW_FRAMEBUFFER = 36009;
    private static final int GL_DEPTH_ATTACHMENT = 36096;
    private static final int GL_DEPTH_STENCIL_ATTACHMENT = 33306;
    private static final int GL_TEXTURE_2D = 3553;
    private static final int GL_FRAMEBUFFER_COMPLETE = 36053;
    private static final int GL_COLOR_BUFFER_BIT = 16384;
    private static final int GL_LINEAR = 9729;
    private static final int GL_NEAREST = 9728;

    private static final double[][] TAPS = BloomMath.linearTaps(BloomMath.gaussian(4, 1.8));

    private static TextureTarget glow;
    private static TextureTarget sceneCopy;
    private static TextureTarget[] levels = new TextureTarget[0];
    private static TextureTarget[] temps = new TextureTarget[0];
    private static int width = -1, height = -1, depthId = -1, builtLevels = -1, builtFirst = -1;
    private static boolean disabled;
    private static boolean glowDrawn;
    private static int savedFramebuffer;

    // Profiling (AVATARBENDING_VFX_PROFILE=1): GPU-synchronous timings of the chain, logged every 5 s.
    private static final boolean PROFILE = System.getenv("AVATARBENDING_VFX_PROFILE") != null;
    private static long profileNanos, profileFrames, profileStart;

    private GlowPipeline() {}

    /** Whether the chain may run this frame at the viewer's settings. */
    public static boolean active() {
        if (disabled || !VfxShaders.postReady() || VfxShaders.mesh() == null) return false;
        return VfxConfig.glowShouldRun();
    }

    /** Throws the buffers away (shader reload, window resize handled lazily). */
    public static void invalidate() {
        RenderSystem.recordRenderCall(GlowPipeline::destroy);
    }

    /**
     * Binds the glow buffer for the {@link VfxDrawQueue}'s second pass, clearing it first.
     * @return false when the chain is off (nothing to do; the caller skips the glow pass)
     */
    static boolean beginGlowPass() {
        if (!active()) return false;
        try {
            if (!ensureTargets()) return false;
            savedFramebuffer = GlStateManager.getBoundFramebuffer();
            GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER, glow.frameBufferId);
            GlStateManager._viewport(0, 0, width, height);
            RenderSystem.clearColor(0f, 0f, 0f, 0f);
            RenderSystem.clear(GL_COLOR_BUFFER_BIT, Minecraft.ON_OSX);
            glowDrawn = true;
            return true;
        } catch (Throwable t) {
            fail("binding the glow buffer", t);
            return false;
        }
    }

    static void endGlowPass() {
        GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER, savedFramebuffer);
        GlStateManager._viewport(0, 0, width, height);
    }

    /**
     * Runs bloom (and heat haze at {@code hazeStrength} > 0) onto the main target. Called once per
     * frame at the end of the level render; always leaves the main target bound for writing.
     */
    public static void process(float hazeStrength, float time) {
        Minecraft mc = Minecraft.getInstance();
        RenderTarget main = mc.getMainRenderTarget();
        if (!glowDrawn || !active()) {
            glowDrawn = false;
            return;
        }
        glowDrawn = false;
        long t0 = 0;
        try {
            if (PROFILE) {
                org.lwjgl.opengl.GL11.glFinish();
                t0 = System.nanoTime();
            }
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            VfxQuality q = VfxConfig.get();
            int n = levels.length;

            // 1. bright pass + downsample into level 0
            ShaderInstance pre = VfxShaders.bloomPrefilter();
            pre.setSampler("DiffuseSampler", glow.getColorTextureId());
            float scale = (float) (1 << Math.max(0, builtFirst - 1));
            pre.safeGetUniform("InTexel").set(scale / width, scale / height);
            pre.safeGetUniform("Threshold").set(0.22f);
            pre.safeGetUniform("Knee").set(0.15f);
            pass(pre, levels[0], false);

            for (int i = 0; i < n; i++) {
                if (i > 0) {
                    pre.setSampler("DiffuseSampler", levels[i - 1].getColorTextureId());
                    pre.safeGetUniform("InTexel").set(0.5f / levels[i - 1].width, 0.5f / levels[i - 1].height);
                    pre.safeGetUniform("Threshold").set(0f);
                    pre.safeGetUniform("Knee").set(0f);
                    pass(pre, levels[i], false);
                }
                blur(levels[i], temps[i], 1f / levels[i].width, 0f);
                blur(temps[i], levels[i], 0f, 1f / levels[i].height);
            }

            // 2. heat haze: re-draw the scene with a masked, rising distortion
            if (hazeStrength > 0.01f && q.heatHaze()) {
                GlStateManager._glBindFramebuffer(GL_READ_FRAMEBUFFER, main.frameBufferId);
                GlStateManager._glBindFramebuffer(GL_DRAW_FRAMEBUFFER, sceneCopy.frameBufferId);
                GlStateManager._glBlitFrameBuffer(0, 0, width, height, 0, 0, width, height, GL_COLOR_BUFFER_BIT, GL_NEAREST);
                ShaderInstance haze = VfxShaders.heatHaze();
                haze.setSampler("SceneSampler", sceneCopy.getColorTextureId());
                haze.setSampler("MaskSampler", levels[Math.min(1, n - 1)].getColorTextureId());
                haze.safeGetUniform("Time").set(time);
                haze.safeGetUniform("Strength").set(Math.min(1.5f, hazeStrength));
                haze.safeGetUniform("Aspect").set(width / (float) height, 1f);
                pass(haze, main, false);
            }

            // 3. composite: fold the levels upward at low resolution (each smaller level added into
            // the next bigger one, weighted so level 0 ends up holding sum(w_i * L_i) / w_0), then add
            // level 0 onto the scene: ONE texture read per screen pixel instead of one per level.
            ShaderInstance copy = VfxShaders.bloomCopy();
            float[] w = BloomMath.levelWeights(n);
            for (int i = n - 1; i >= 1; i--) {
                copy.setSampler("DiffuseSampler", levels[i].getColorTextureId());
                copy.safeGetUniform("Intensity").set(w[i] / w[i - 1]);
                pass(copy, levels[i - 1], true);
            }
            copy.setSampler("DiffuseSampler", levels[0].getColorTextureId());
            copy.safeGetUniform("Intensity").set(q.bloomIntensity() * w[0]);
            pass(copy, main, true);

            if (PROFILE) {
                org.lwjgl.opengl.GL11.glFinish();
                profileNanos += System.nanoTime() - t0;
                profileFrames++;
                long now = System.nanoTime();
                if (profileStart == 0) profileStart = now;
                if (now - profileStart > 5_000_000_000L) {
                    AvatarBending.LOGGER.info("VFX glow chain: {} ms/frame avg over {} frames ({} levels from 1/{}, haze {}), fps {}",
                            String.format("%.2f", profileNanos / 1e6 / Math.max(1, profileFrames)), profileFrames, n,
                            1 << builtFirst, hazeStrength > 0.01f && q.heatHaze(), mc.getFps());
                    profileNanos = 0;
                    profileFrames = 0;
                    profileStart = now;
                }
            }
        } catch (Throwable t) {
            fail("running the bloom chain", t);
        } finally {
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.enableDepthTest();
            RenderSystem.depthMask(true);
            main.bindWrite(true);
            resetBlendTracking();
        }
    }

    /**
     * Vanilla's {@code BlendMode.apply} remembers the last shader blend it applied and skips an equal one.
     * Vanilla's additive {@code RenderType.eyes} relies on that: its shader JSON says srcalpha/1-srcalpha,
     * the render type sets additive first, and the shader's apply is a no-op only while the remembered
     * mode is that same translucent one. Our own shaders (bloom, vfx mesh) have other blend modes and
     * leave the memory on one of them, so the next frame's eyes shader re-applied alpha blending over
     * the additive func and every eyes sprite drew as an opaque black rectangle (finding F-14). Flipping
     * through an opaque and then the vanilla translucent mode puts the memory back where vanilla has it.
     */
    public static void resetBlendTracking() {
        new com.mojang.blaze3d.shaders.BlendMode().apply();
        new com.mojang.blaze3d.shaders.BlendMode(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA, GL_FUNC_ADD).apply();
        RenderSystem.disableBlend();
        RenderSystem.defaultBlendFunc();
    }

    private static final int GL_SRC_ALPHA = 770, GL_ONE_MINUS_SRC_ALPHA = 771, GL_FUNC_ADD = 32774;

    private static void blur(TextureTarget from, TextureTarget to, float dx, float dy) {
        ShaderInstance blur = VfxShaders.bloomBlur();
        blur.setSampler("DiffuseSampler", from.getColorTextureId());
        blur.safeGetUniform("Direction").set(dx, dy);
        blur.safeGetUniform("Offsets").set((float) TAPS[0][0], (float) TAPS[0][1], (float) TAPS[0][2]);
        blur.safeGetUniform("Weights").set((float) TAPS[1][0], (float) TAPS[1][1], (float) TAPS[1][2]);
        pass(blur, to, false);
    }

    /** Draws one fullscreen quad with {@code shader} into {@code target}. */
    private static void pass(ShaderInstance shader, RenderTarget target, boolean additive) {
        target.bindWrite(true);
        shader.apply();
        if (additive) {
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.disableBlend();
        }
        BufferBuilder bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        bb.vertex(-1, -1, 0).endVertex();
        bb.vertex(1, -1, 0).endVertex();
        bb.vertex(1, 1, 0).endVertex();
        bb.vertex(-1, 1, 0).endVertex();
        BufferUploader.draw(bb.end());
        shader.clear();
    }

    /** (Re)builds the buffers when the window, the main depth texture or the quality changed. */
    private static boolean ensureTargets() {
        RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
        VfxQuality q = VfxConfig.get();
        int n = Math.max(1, Math.min(BloomMath.MAX_LEVELS, q.bloomLevels()));
        int first = Math.max(1, q.bloomFirstLevel());
        if (glow != null && width == main.width && height == main.height && depthId == main.getDepthTextureId()
                && builtLevels == n && builtFirst == first) {
            return true;
        }
        destroy();
        width = main.width;
        height = main.height;
        depthId = main.getDepthTextureId();
        glow = new TextureTarget(width, height, false, Minecraft.ON_OSX);
        glow.setFilterMode(GL_LINEAR);
        GlStateManager._glBindFramebuffer(GL_FRAMEBUFFER, glow.frameBufferId);
        int attachment = main.isStencilEnabled() ? GL_DEPTH_STENCIL_ATTACHMENT : GL_DEPTH_ATTACHMENT;
        GlStateManager._glFramebufferTexture2D(GL_FRAMEBUFFER, attachment, GL_TEXTURE_2D, depthId, 0);
        int status = GlStateManager.glCheckFramebufferStatus(GL_FRAMEBUFFER);
        main.bindWrite(true);
        if (status != GL_FRAMEBUFFER_COMPLETE) {
            fail("attaching the main depth buffer to the glow buffer (status " + status + ")", null);
            return false;
        }
        sceneCopy = new TextureTarget(width, height, false, Minecraft.ON_OSX);
        levels = new TextureTarget[n];
        temps = new TextureTarget[n];
        for (int i = 0; i < n; i++) {
            int lw = BloomMath.levelSize(width, first + i), lh = BloomMath.levelSize(height, first + i);
            levels[i] = new TextureTarget(lw, lh, false, Minecraft.ON_OSX);
            temps[i] = new TextureTarget(lw, lh, false, Minecraft.ON_OSX);
            levels[i].setFilterMode(GL_LINEAR);
            temps[i].setFilterMode(GL_LINEAR);
        }
        builtLevels = n;
        builtFirst = first;
        main.bindWrite(true);
        return true;
    }

    private static void destroy() {
        if (glow != null) glow.destroyBuffers();
        if (sceneCopy != null) sceneCopy.destroyBuffers();
        for (TextureTarget t : levels) if (t != null) t.destroyBuffers();
        for (TextureTarget t : temps) if (t != null) t.destroyBuffers();
        glow = null;
        sceneCopy = null;
        levels = new TextureTarget[0];
        temps = new TextureTarget[0];
        width = height = depthId = builtLevels = builtFirst = -1;
    }

    private static void fail(String what, Throwable t) {
        disabled = true;
        AvatarBending.LOGGER.error("VFX bloom disabled for this session: failed {}. Effects still draw, without glow.",
                what, t);
        try {
            destroy();
        } catch (Throwable ignored) {
            // already failing; never throw out of the render loop
        }
        Minecraft.getInstance().getMainRenderTarget().bindWrite(true);
    }
}
