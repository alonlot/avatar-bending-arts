package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Paints the ice-dodging mark on the forehead (water spec 5/6). Renders the player model's
 * inflated {@code hat} part with a skin-layout texture that is opaque only on the forehead
 * rows of the hat front, so the paint sits just above the skin and follows every head pose.
 * Hidden when the player wears something on their head (the paint is under the helmet).
 */
public class IceDodgingMarkLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    public IceDodgingMarkLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    private static ResourceLocation texture(String mark) {
        return new ResourceLocation(AvatarBending.MODID, "textures/entity/water/ice_dodging_mark_" + mark + ".png");
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        if (player.isInvisible() || !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) return;
        String mark = IceDodgingMarkClient.get(player.getId());
        if (mark.isEmpty()) return;
        ModelPart hat = getParentModel().hat;
        boolean wasVisible = hat.visible;
        hat.visible = true; // the paint shows even if the player hides their skin's hat layer
        hat.render(poseStack, buffers.getBuffer(RenderType.entityTranslucent(texture(mark))), packedLight,
                LivingEntityRenderer.getOverlayCoords(player, 0.0f));
        hat.visible = wasVisible;
    }
}
