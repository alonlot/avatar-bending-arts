package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.LargeEarthCoinEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * The large earth coin (earth spec 6): the Earth Kingdom insignia made physical, a stone disc
 * 3 blocks across with a 1-block square hole.
 *
 * <p>Two parts. The rim is a stepped disc of boxes (twelve 4-pixel rows following a 24-pixel
 * radius, the middle four split round the hole) that gives the coin its half-block thickness and
 * the hole its inner walls. Each face is one quad carrying {@code large_earth_coin_face.png}, an
 * alpha-cut disc with the carved ring, the raised square boss and the hole, drawn a hair in front
 * of the rim so the face reads round rather than stepped. This replaces the plan's box-UV-only coin
 * (plan Deviation 9: "no centred emblem"). Built upright in the XY plane; laid flat by a 90 degree
 * X rotation.
 */
public class LargeEarthCoinRenderer extends EntityRenderer<LargeEarthCoinEntity> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(AvatarBending.MODID, "large_earth_coin"), "main");
    private static final ResourceLocation RIM =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/large_earth_coin.png");
    private static final ResourceLocation FACE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/large_earth_coin_face.png");
    /** Face quad offset in front of the rim, in blocks (avoids z-fighting with the box faces). */
    private static final float FACE_OFFSET = 0.004f;

    private final ModelPart disc;

    public LargeEarthCoinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.disc = context.bakeLayer(LAYER).getChild("disc");
        this.shadowRadius = 1.2f;
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        CubeListBuilder b = CubeListBuilder.create();
        for (int row = 0; row < 12; row++) {
            float y0 = row * 4f;
            float mid = y0 + 2f - 24f;
            int half = (int) Math.floor(Math.sqrt(24f * 24f - mid * mid));
            if (row >= 4 && row < 8) {
                b.texOffs(0, 0).addBox(-half, y0, -4f, half - 8, 4f, 8f);
                b.texOffs(0, 0).addBox(8f, y0, -4f, half - 8, 4f, 8f);
            } else {
                b.texOffs(0, 0).addBox(-half, y0, -4f, half * 2, 4f, 8f);
            }
        }
        mesh.getRoot().addOrReplaceChild("disc", b, PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(LargeEarthCoinEntity coin, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-coin.getYRot()));
        if (coin.isFlat()) {
            pose.translate(0.0, LargeEarthCoinEntity.THICKNESS / 2, 0.0);
            pose.mulPose(Axis.XP.rotationDegrees(90f));
            pose.translate(0.0, -LargeEarthCoinEntity.HEIGHT / 2, 0.0);
        }
        disc.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(RIM)), light, OverlayTexture.NO_OVERLAY);
        VertexConsumer face = buffers.getBuffer(RenderType.entityCutoutNoCull(FACE));
        float z = 4f / 16f + FACE_OFFSET;
        faceQuad(face, pose.last().pose(), pose.last().normal(), -z, -1f, light, false);
        faceQuad(face, pose.last().pose(), pose.last().normal(), z, 1f, light, true);
        pose.popPose();
        super.render(coin, entityYaw, partialTicks, pose, buffers, light);
    }

    /** One face of the disc: x -1.5..1.5, y 0..3 blocks, at depth z. */
    private static void faceQuad(VertexConsumer vc, Matrix4f m, Matrix3f n, float z, float nz, int light, boolean mirror) {
        float r = (float) LargeEarthCoinEntity.RADIUS;
        float h = (float) LargeEarthCoinEntity.HEIGHT;
        float u0 = mirror ? 1f : 0f;
        float u1 = mirror ? 0f : 1f;
        vertex(vc, m, n, -r, 0f, z, u0, 1f, nz, light);
        vertex(vc, m, n, r, 0f, z, u1, 1f, nz, light);
        vertex(vc, m, n, r, h, z, u1, 0f, nz, light);
        vertex(vc, m, n, -r, h, z, u0, 0f, nz, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                               float u, float v, float nz, int light) {
        vc.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(n, 0f, 0f, nz).endVertex();
    }

    @Override
    public ResourceLocation getTextureLocation(LargeEarthCoinEntity coin) {
        return RIM;
    }
}
