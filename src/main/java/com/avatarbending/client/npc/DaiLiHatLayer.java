package com.avatarbending.client.npc;

import com.avatarbending.AvatarBending;
import com.avatarbending.npc.NpcBenderEntity;
import com.avatarbending.npc.NpcNation;
import com.avatarbending.npc.NpcRole;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

/**
 * The Earth Kingdom agent's wide, flat, stepped conical hat: an overhanging brim over a low cone with a
 * lighter band at its foot, worn over the head of every {@link NpcRole#AGENT} Earth Kingdom NPC.
 * Original geometry; the texture is {@code textures/entity/npc/dai_li_hat.png}.
 */
public class DaiLiHatLayer extends RenderLayer<NpcBenderEntity, NpcPlayerModel> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            new ResourceLocation(AvatarBending.MODID, "agent_hat"), "main");
    private static final ResourceLocation TEXTURE = new ResourceLocation(AvatarBending.MODID, "textures/entity/npc/dai_li_hat.png");

    private final ModelPart hat;

    public DaiLiHatLayer(RenderLayerParent<NpcBenderEntity, NpcPlayerModel> parent, ModelPart hat) {
        super(parent);
        this.hat = hat;
    }

    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // y is negative upward; the head's top face sits at y = -8.
        root.addOrReplaceChild("hat", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8f, -9f, -8f, 16f, 1f, 16f)
                .texOffs(0, 18).addBox(-6f, -10f, -6f, 12f, 1f, 12f)
                .texOffs(0, 32).addBox(-4f, -11f, -4f, 8f, 1f, 8f)
                .texOffs(0, 42).addBox(-2f, -12f, -2f, 4f, 1f, 4f)
                .texOffs(0, 48).addBox(-1f, -13f, -1f, 2f, 1f, 2f),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, NpcBenderEntity npc, float limbSwing,
                       float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (npc.nation() != NpcNation.EARTH_KINGDOM || npc.getRole() != NpcRole.AGENT || npc.isInvisible()) return;
        pose.pushPose();
        getParentModel().head.translateAndRotate(pose);
        VertexConsumer vc = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        hat.render(pose, vc, light, OverlayTexture.NO_OVERLAY, 1f, 1f, 1f, 1f);
        pose.popPose();
    }
}
