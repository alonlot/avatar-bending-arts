package com.avatarbending.client.earth;

import com.avatarbending.core.earth.EarthStatus;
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
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Rock Gloves rock shoes (earth spec #9): chunky grey stone boots over both feet while the shoes
 * status is on, so the slide, the wall cling and the ceiling hang are seen to be done in stone.
 * Keyed on the client copy of the caster's statuses.
 */
public class RockShoesLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    /** Game time the status was first seen on, by entity id (render thread). */
    private static final Map<Integer, Long> SINCE = new HashMap<>();

    public RockShoesLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        int id = player.getId();
        if (!ClientEarthStatuses.has(id, EarthStatus.ROCK_SHOES)) {
            SINCE.remove(id);
            return;
        }
        long now = player.level().getGameTime();
        long since = SINCE.computeIfAbsent(id, k -> now);
        float progress = RockShoeGeometry.formProgress((int) (now - since), partialTick);
        if (progress <= 0f) return;
        BlockState state = Blocks.ANDESITE.defaultBlockState();
        if (state.getRenderShape() != RenderShape.MODEL) return;
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        boot(pose, buffers, light, blocks, state, model.rightLeg, progress);
        boot(pose, buffers, light, blocks, state, model.leftLeg, progress);
    }

    private static void boot(PoseStack pose, MultiBufferSource buffers, int light, BlockRenderDispatcher blocks,
                             BlockState state, ModelPart leg, float progress) {
        if (!leg.visible) return;
        pose.pushPose();
        leg.translateAndRotate(pose);
        for (ArmBox b : RockShoeGeometry.boot(progress)) {
            pose.pushPose();
            pose.translate(b.x() / 16f, b.y() / 16f, b.z() / 16f);
            pose.scale(b.sx() / 16f, b.sy() / 16f, b.sz() / 16f);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }
}
