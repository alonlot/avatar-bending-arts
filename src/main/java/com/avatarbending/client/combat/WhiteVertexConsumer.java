package com.avatarbending.client.combat;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * A {@link VertexConsumer} that forces every vertex to the white overlay and full light: how a body
 * renders "white" for the impact flash (fight-feel SPEC 1.4). The vanilla overlay texture mixes the
 * body colour toward white by up to 75% at overlay u = 15 (the strongest the creeper flash uses),
 * and the full-bright light removes the shading, so the body reads as a flat white silhouette.
 * No mixin: the entity renderer is simply handed this wrapper through {@link Source}.
 */
public final class WhiteVertexConsumer implements VertexConsumer {
    /** Overlay u of the strongest white; v 10 = no red hurt tint. */
    static final int WHITE_U = 15;
    static final int NO_HURT_V = 10;
    /** Full block and sky light. */
    static final int FULL_LIGHT = 0xF000F0;
    static final int WHITE_OVERLAY = OverlayTexture.pack(WHITE_U, NO_HURT_V);

    private final VertexConsumer parent;

    public WhiteVertexConsumer(VertexConsumer parent) { this.parent = parent; }

    @Override
    public VertexConsumer vertex(double x, double y, double z) { parent.vertex(x, y, z); return this; }

    @Override
    public VertexConsumer color(int r, int g, int b, int a) { parent.color(r, g, b, a); return this; }

    @Override
    public VertexConsumer uv(float u, float v) { parent.uv(u, v); return this; }

    @Override
    public VertexConsumer overlayCoords(int u, int v) { parent.overlayCoords(WHITE_U, NO_HURT_V); return this; }

    @Override
    public VertexConsumer uv2(int u, int v) { parent.uv2(FULL_LIGHT & 0xFFFF, FULL_LIGHT >> 16 & 0xFFFF); return this; }

    /** The single-int paths (default methods that would otherwise forward the caller's overlay and light unchanged). */
    @Override
    public VertexConsumer overlayCoords(int packed) { parent.overlayCoords(WHITE_U, NO_HURT_V); return this; }

    @Override
    public VertexConsumer uv2(int packed) { parent.uv2(FULL_LIGHT & 0xFFFF, FULL_LIGHT >> 16 & 0xFFFF); return this; }

    @Override
    public VertexConsumer normal(float x, float y, float z) { parent.normal(x, y, z); return this; }

    @Override
    public void endVertex() { parent.endVertex(); }

    @Override
    public void defaultColor(int r, int g, int b, int a) { parent.defaultColor(r, g, b, a); }

    @Override
    public void unsetDefaultColor() { parent.unsetDefaultColor(); }

    /** The bulk path models use; overlay and light are replaced before they reach the buffer. */
    @Override
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha,
                       float u, float v, int overlay, int light, float nx, float ny, float nz) {
        parent.vertex(x, y, z, red, green, blue, alpha, u, v, WHITE_OVERLAY, FULL_LIGHT, nx, ny, nz);
    }

    /** Hands every render type's buffer back wrapped. */
    public static final class Source implements MultiBufferSource {
        private final MultiBufferSource parent;

        public Source(MultiBufferSource parent) { this.parent = parent; }

        @Override
        public VertexConsumer getBuffer(RenderType type) {
            return new WhiteVertexConsumer(parent.getBuffer(type));
        }
    }
}
