package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.animal.IronGolem;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Ruling P-8: Huu's vine construct is the vanilla iron-golem model wearing an original
 * dark moss-and-vine texture ({@code build_scripts/water/gen_huu_vine_texture.py}), drawn about
 * 1.85x so it stands 5 blocks tall (3x the bender), with dangling vine tentacles hung round the
 * body so the silhouette is a heap of strands rather than a clean golem.
 */
public class HuuVineRenderer extends IronGolemRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water/huu_vine.png");
    /** Golem model is 2.7 blocks tall; the entity box is 5.0. */
    static final float SCALE = 1.85f;
    private static final int STRANDS = 16;
    private static final int SEGMENTS = 7;

    public HuuVineRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public ResourceLocation getTextureLocation(IronGolem entity) { return TEXTURE; }

    @Override
    protected void scale(IronGolem entity, PoseStack pose, float partialTick) {
        super.scale(entity, pose, partialTick);
        pose.scale(SCALE, SCALE, SCALE);
    }

    @Override
    public void render(IronGolem entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partialTick, pose, buffers, light);
        float t = entity.tickCount + partialTick;
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        pose.pushPose();
        for (int i = 0; i < STRANDS; i++) {
            float a = i * 2.39996f;                       // golden angle: even spread
            float r = 0.7f + 0.35f * ((i * 7) % 5) / 4f;
            float startY = 2.2f + 2.1f * ((i * 5) % 8) / 7f;
            float len = 1.8f + 1.8f * ((i * 3) % 5) / 4f;
            float sway = Mth.sin(t * 0.08f + i * 1.7f) * 0.25f;
            float x0 = Mth.cos(a) * r, z0 = Mth.sin(a) * r;
            float px = x0, py = startY, pz = z0;
            for (int s = 0; s < SEGMENTS; s++) {
                float f = (s + 1) / (float) SEGMENTS;
                // Hangs down, bows outward first, then swings with the sway.
                float nx = x0 + Mth.cos(a) * 0.55f * Mth.sin(f * Mth.PI * 0.8f) + sway * f * -Mth.sin(a);
                float nz = z0 + Mth.sin(a) * 0.55f * Mth.sin(f * Mth.PI * 0.8f) + sway * f * Mth.cos(a);
                float ny = startY - len * f;
                float w = 0.17f * (1f - 0.55f * f);        // 0.34 block at the root, tapering
                segment(vc, pose.last().pose(), pose.last().normal(), px, py, pz, nx, ny, nz, w, light);
                px = nx; py = ny; pz = nz;
            }
        }
        pose.popPose();
    }

    /** Two crossed quads (a strand of 2w thickness) from one point to the next. */
    private static void segment(VertexConsumer vc, Matrix4f m, Matrix3f n, float x0, float y0, float z0,
                                float x1, float y1, float z1, float w, int light) {
        for (int k = 0; k < 2; k++) {
            float dx = k == 0 ? w : 0, dz = k == 0 ? 0 : w;
            // UVs inside the body skin: a flat dark moss patch.
            float u0 = 18 / 128f, u1 = 22 / 128f, v0 = 56 / 128f, v1 = 59 / 128f;
            v(vc, m, n, x0 - dx, y0, z0 - dz, u0, v0, light);
            v(vc, m, n, x0 + dx, y0, z0 + dz, u1, v0, light);
            v(vc, m, n, x1 + dx, y1, z1 + dz, u1, v1, light);
            v(vc, m, n, x1 - dx, y1, z1 - dz, u0, v1, light);
        }
    }

    private static void v(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                          float u, float vv, int light) {
        vc.vertex(m, x, y, z).color(215, 220, 210, 255).uv(u, vv)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0f, 1f, 0f).endVertex();
    }
}
