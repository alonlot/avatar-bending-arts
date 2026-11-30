package com.avatarbending.client.earth;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * The seismic overlay's render types (no shaders of our own: vanilla's position-colour and lines
 * shaders). All are translucent with depth test ALWAYS (GL 519) and colour-only writes, so what the
 * sense feels shows through walls, floors and dust, and never hides anything behind it. Built only
 * from public {@link RenderStateShard} constructors (javap-verified against the 1.20.1 mapped jar);
 * every GL state the shards change is restored by their own clear runnables (blend off + default
 * blend func; the depth shard restores LEQUAL). The lines keep the builder's default line state,
 * which vanilla draws 2.5 px wide (scaled up on wide windows); {@code LineStateShard} itself is
 * not public.
 */
public final class SeismicRenderTypes {
    private static final int GL_ALWAYS = 519;

    private static RenderStateShard.TransparencyStateShard translucent() {
        return new RenderStateShard.TransparencyStateShard("avatarbending_seismic_translucent",
                () -> {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                },
                () -> {
                    RenderSystem.disableBlend();
                    RenderSystem.defaultBlendFunc();
                });
    }

    private static RenderType.CompositeState fillState(boolean cull) {
        return RenderType.CompositeState.builder()
                .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                .setTransparencyState(translucent())
                .setDepthTestState(new RenderStateShard.DepthTestStateShard("always", GL_ALWAYS))
                .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                .setCullState(new RenderStateShard.CullStateShard(cull))
                .createCompositeState(false);
    }

    /** Flat translucent quads seen from both sides (rings, cavity cells). */
    private static final RenderType FILL = RenderType.create("avatarbending_seismic_fill",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false, fillState(false));

    /** A creature's body as one flat colour (front faces only, so it reads as a solid shape). */
    private static final RenderType SILHOUETTE = RenderType.create("avatarbending_seismic_silhouette",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 16384, false, false, fillState(true));

    private static final RenderType LINES = RenderType.create("avatarbending_seismic_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL, VertexFormat.Mode.LINES, 4096, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getRendertypeLinesShader))
                    .setTransparencyState(translucent())
                    .setDepthTestState(new RenderStateShard.DepthTestStateShard("always", GL_ALWAYS))
                    .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                    .setCullState(new RenderStateShard.CullStateShard(false))
                    .createCompositeState(false));

    private SeismicRenderTypes() {}

    public static RenderType fill() {
        return FILL;
    }

    public static RenderType silhouette() {
        return SILHOUETTE;
    }

    public static RenderType lines() {
        return LINES;
    }
}
