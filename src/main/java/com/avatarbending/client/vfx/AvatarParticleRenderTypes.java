package com.avatarbending.client.vfx;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureManager;

/**
 * Additive, non-depth-writing render type for flame particles. Modelled on vanilla's
 * ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT (net.minecraft.client.particle.ParticleRenderType)
 * but with additive blending instead of translucency, and depth writes off so stacked flames
 * glow rather than occlude.
 *
 * Binds {@code TextureAtlas.LOCATION_PARTICLES} - the shared stitched particle atlas - exactly
 * like vanilla's own PARTICLE_SHEET_OPAQUE/TRANSLUCENT do (verified against the real 1.20.1
 * ParticleRenderType bytecode). Every particle's quad UVs come from a TextureAtlasSprite handed
 * out by the SpriteSet, and those UVs are coordinates within this shared atlas, not within
 * flame_sheet.png's own pixel space - binding the raw source PNG here instead would sample the
 * wrong pixels entirely.
 *
 * <p><b>Draw order within this bucket is FIFO, not distance-sorted.</b> Verified against the
 * real 1.20.1 {@code ParticleEngine} bytecode: its {@code particles} field is
 * {@code Map<ParticleRenderType, Queue<Particle>>} - a plain queue per render type, with no
 * distance comparator. Forge's own particle-render-type comparator only orders which
 * <i>bucket</i> (which {@code ParticleRenderType}) draws before another, e.g. so opaque draws
 * before translucent; it says nothing about the order particles within one bucket - this one -
 * are drawn in. That is harmless for {@code FLAME_ADDITIVE}: additive blending
 * ({@code SRC_ALPHA, ONE}) commutes, so drawing embers in spawn order instead of back-to-front
 * produces the same final pixels. It would NOT be harmless for a future non-additive (alpha-
 * blended) particle sharing this render type - that would need genuine distance sorting, which
 * nothing in this class or {@code ParticleEngine} provides.
 */
public final class AvatarParticleRenderTypes {

    public static final ParticleRenderType FLAME_ADDITIVE = new ParticleRenderType() {
        @Override
        public void begin(BufferBuilder buffer, TextureManager textureManager) {
            RenderSystem.setShader(GameRenderer::getParticleShader);
            RenderSystem.setShaderTexture(0, TextureAtlas.LOCATION_PARTICLES);
            RenderSystem.enableBlend();
            RenderSystem.blendFunc(
                    com.mojang.blaze3d.platform.GlStateManager.SourceFactor.SRC_ALPHA,
                    com.mojang.blaze3d.platform.GlStateManager.DestFactor.ONE); // additive
            RenderSystem.depthMask(false); // never occludes or z-fights with other flames
            buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.PARTICLE);
        }

        @Override
        public void end(Tesselator tesselator) {
            tesselator.end();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
            // C-2: disableBlend() turns blending off but leaves the blend FUNCTION set to the
            // additive (SRC_ALPHA, ONE) pair begin() configured above. Vanilla's ParticleEngine
            // ends its own render pass with only depthMask(true)/disableBlend() (verified against
            // the real 1.20.1 bytecode) and never resets the function, and LevelRenderer's
            // renderSnowAndRain (which runs later the same frame) calls enableBlend() with no
            // blendFunc call of its own, relying on the ambient default. Left unrestored, weather
            // rendered in the same frame as any live flame ember picks up this additive function
            // and washes the sky out - no crash, nothing in the log. RIBBON_ADDITIVE already
            // restores this; this render type must match it.
            RenderSystem.defaultBlendFunc();
        }

        @Override
        public String toString() {
            return "avatarbending:flame_additive";
        }
    };

    private AvatarParticleRenderTypes() {}
}
