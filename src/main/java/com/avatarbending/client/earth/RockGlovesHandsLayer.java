package com.avatarbending.client.earth;

import com.avatarbending.client.anim.PlayerAnimDriver;
import com.avatarbending.ability.earth.RockGloves;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Rock Gloves (#9): the two stone hands form on the caster's wrists during the windup (about 0.3 s)
 * and stay until the push sends them off, so the hands are seen to be stone before they fly. Keyed on
 * what the client already knows: the caster's charge (windup) and the release clip's running tick.
 */
public class RockGlovesHandsLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final String ABILITY = "avatarbending:rock_gloves";
    private static final ResourceLocation RELEASE = new ResourceLocation(RockGloves.RELEASE_CLIP);

    public RockGlovesHandsLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        float progress = RockHandGeometry.formProgress(PlayerAnimDriver.chargeTicks(player, ABILITY),
                PlayerAnimDriver.clipTick(player, RELEASE), RockGloves.LIFT_TICKS, partialTick);
        if (progress <= 0f) return;
        BlockState state = ArmorRockLook.rock(Blocks.DIRT.defaultBlockState());
        if (state.getRenderShape() != RenderShape.MODEL) return;
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        hand(pose, buffers, light, blocks, state, model.rightArm, true, progress);
        hand(pose, buffers, light, blocks, state, model.leftArm, false, progress);
    }

    private static void hand(PoseStack pose, MultiBufferSource buffers, int light, BlockRenderDispatcher blocks,
                             BlockState state, ModelPart arm, boolean right, float progress) {
        if (!arm.visible) return;
        pose.pushPose();
        arm.translateAndRotate(pose);
        for (ArmBox b : RockHandGeometry.wristHand(right, progress)) {
            pose.pushPose();
            pose.translate(b.x() / 16f, b.y() / 16f, b.z() / 16f);
            pose.scale(b.sx() / 16f, b.sy() / 16f, b.sz() / 16f);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }
}
