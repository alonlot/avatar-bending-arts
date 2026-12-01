package com.avatarbending.client.earth;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;

/**
 * The seismic overlay's render types (no shaders of our own: vanilla's position-colour and lines
 * shaders). All are translucent with the depth test switched OFF and colour-only writes, so what the
 * sense feels shows through walls, floors and dust, and never hides anything behind it.
 *
 * <p>The depth test is switched off by this class's own transparency shard, not by a
 * {@code DepthTestStateShard(GL_ALWAYS)}: vanilla's depth shard does NOTHING for GL_ALWAYS (it
 * assumes the test is already off, as it is for the HUD), and in the level's render stages the
 * test is on - the first recording showed rings on the floor but nothing under it or behind a
 * wall. Setup disables the test, clear re-enables it (its state in every level stage). Built only
 * from public {@link RenderStateShard} constructors (javap-verified against the 1.20.1 mapped jar). The lines keep the builder's default line state,
 * which vanilla draws 2.5 px wide (scaled up on wide windows); {@code LineStateShard} itself is
 * not public.
 */
public final class SeismicRenderTypes {
    private static final int GL_ALWAYS = 519;

    private static RenderStateShard.TransparencyStateShard translucent() {
        return new RenderStateShard.TransparencyStateShard("avatarbending_seismic_see_through",
                () -> {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.disableDepthTest();
                },
                () -> {
                    RenderSystem.enableDepthTest();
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

    /** Depth-tested translucent quads: ground rings and ripples, hidden by the caster's own body and by walls. */
    private static final RenderType FILL_DEPTH = RenderType.create("avatarbending_seismic_fill_depth",
            DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 8192, false, false,
            RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getPositionColorShader))
                    .setTransparencyState(new RenderStateShard.TransparencyStateShard("avatarbending_seismic_ground",
                            () -> {
                                RenderSystem.enableBlend();
                                RenderSystem.defaultBlendFunc();
                            },
                            () -> {
                                RenderSystem.disableBlend();
                                RenderSystem.defaultBlendFunc();
                            }))
                    .setDepthTestState(new RenderStateShard.DepthTestStateShard("lequal", 515))
                    .setWriteMaskState(new RenderStateShard.WriteMaskStateShard(true, false))
                    .setCullState(new RenderStateShard.CullStateShard(false))
                    .createCompositeState(false));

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

    public static RenderType fillDepth() {
        return FILL_DEPTH;
    }

    public static RenderType silhouette() {
        return SILHOUETTE;
    }

    public static RenderType lines() {
        return LINES;
    }
}
