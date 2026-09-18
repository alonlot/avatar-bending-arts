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
        }

        @Override
        public String toString() {
            return "avatarbending:flame_additive";
        }
    };

    private AvatarParticleRenderTypes() {}
}
