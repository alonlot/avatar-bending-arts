package com.avatarbending.client.vfx;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * The mod's particle render types. Both bind the shared particle atlas
 * ({@code TextureAtlas.LOCATION_PARTICLES}) like vanilla's sheets do, since sprite UVs are atlas
 * coordinates, and never write depth.
 *
 * <ul>
 *   <li>{@link #VFX_EMISSIVE} (VFX engine upgrade): the vfx_particle shader - premultiplied output,
 *       part glow and part cel shape ({@code Opacity} 0.35), white-hot top value band - so flames
 *       read as drawn shapes in daylight and still glow at night. Falls back to
 *       {@link #FLAME_ADDITIVE}'s look if the shader did not load.</li>
 *   <li>{@link #FLAME_ADDITIVE}: plain additive with vanilla's particle shader (the original look,
 *       and the fallback).</li>
 * </ul>
 *
 * <p>Draw order within a bucket is FIFO (vanilla keeps a plain queue per render type). That is
 * harmless here: additive light commutes, and the 35% cover of the emissive type is too faint for
 * the order to show. Every {@code end} restores the default blend function (C-2: weather drawn
 * later in the frame relies on it).
 */
public final class AvatarParticleRenderTypes {

    /** How much an emissive particle covers what is behind it (0 = pure light). */
    public static final float EMISSIVE_OPACITY = 0.35f;

    public static final ParticleRenderType FLAME_ADDITIVE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textureManager) {
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
            RenderSystem.depthMask(false);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }

        @Override
        public String toString() {
            return "avatarbending:flame_additive";
        }
    };

    public static final ParticleRenderType VFX_EMISSIVE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textureManager) {
            ShaderInstance shader = VfxShaders.particle();
            if (shader == null) {
                FLAME_ADDITIVE.begin(buffer, textureManager);
                return;
            }
            RenderSystem.setShader(VfxShaders::particle);
            shader.safeGetUniform("Opacity").set(EMISSIVE_OPACITY);
            shader.safeGetUniform("HotCore").set(1f);
            shader.safeGetUniform("Emission").set(1f);
            shader.safeGetUniform("Flat").set(0f);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.depthMask(false);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }

        @Override
        public String toString() {
            return "avatarbending:vfx_emissive";
        }
    };

    /**
     * Flat fire (fight feel 2.1, ramps with {@code VfxRamp.flat()}): the same shader with a hard-edged cel
     * silhouette, the ramp's tone unshaded, no white-hot band and nearly opaque cover, so a flame is a flat
     * shape in the ramp's tones instead of an additive glow. Without the shader it falls back to plain alpha blending.
     */
    public static final ParticleRenderType VFX_FLAT = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textureManager) {
            ShaderInstance shader = VfxShaders.particle();
            if (shader == null) {
                RenderSystem.setShader(GameRenderer::getParticleShader);
                RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.depthMask(false);
                buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
                return;
            }
            RenderSystem.setShader(VfxShaders::particle);
            shader.safeGetUniform("Opacity").set(1f);
            shader.safeGetUniform("HotCore").set(0f);
            shader.safeGetUniform("Emission").set(1f);
            shader.safeGetUniform("Flat").set(1f);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
            RenderSystem.depthMask(false);
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            RenderSystem.defaultBlendFunc();
        }

        @Override
        public String toString() {
            return "avatarbending:vfx_flat";
        }
    };

    private AvatarParticleRenderTypes() {}
}
