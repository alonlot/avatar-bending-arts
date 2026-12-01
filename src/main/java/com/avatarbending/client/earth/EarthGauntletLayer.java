package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.RockBindingConstruct;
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
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Earth Gauntlet (#4): the rock sheathing the bender's fist, drawn ON the arm (so it follows the
 * Hung Gar clip's punch exactly, the arm part already carries playerAnimator's pose), with the
 * carried block's own model (P-15). The sheath grows over the fist in the first ticks of the
 * construct's life (the rock climbing out of the ground onto the hand) and is a chunky, slightly
 * jagged mitt: a block round the forearm and fist plus a knuckle plate.
 */
public class EarthGauntletLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float GROW_TICKS = 5f;
    /** Sheath size against the plain mitt it replaced, so the fist reads as stone at the recorder's distance. */
    private static final float SCALE = 1.3f;

    public EarthGauntletLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        RockBindingConstruct rock = RockBindingConstruct.clientGauntletOn(player.getId());
        if (rock == null) return;
        BlockState state = rock.carried();
        if (state.getRenderShape() != RenderShape.MODEL) return;
        float grow = Math.min(1f, (rock.tickCount + partialTick) / GROW_TICKS);
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        sheath(pose, buffers, light, blocks, state, model.rightArm, true, grow);
        if (rock.shape() == RockBindingConstruct.Shape.GAUNTLETS) {
            sheath(pose, buffers, light, blocks, state, model.leftArm, false, grow);
        }
    }

    /** Arm-local px: the arm cube is x -3..1 (right) / -1..3 (left), y -2..10, z -2..2; y grows down. */
    private static void sheath(PoseStack pose, MultiBufferSource buffers, int light, BlockRenderDispatcher blocks,
                               BlockState state, ModelPart arm, boolean right, float grow) {
        if (!arm.visible) return;
        pose.pushPose();
        arm.translateAndRotate(pose);
        float cx = right ? -1f : 1f;
        float k = SCALE;
        // forearm from the elbow (y 4) to the wrist, built up from the fist as the rock climbs on
        float top = 14.0f - 10.0f * grow;
        box(pose, buffers, light, blocks, state, cx - 3.2f * k, top, -3.2f * k, 6.4f * k, 9.5f - top, 6.4f * k);
        if (grow >= 1f) {
            // wrist cuff: a wider collar ringing the wrist
            box(pose, buffers, light, blocks, state, cx - 4.4f * k, 7.0f, -4.4f * k, 8.8f * k, 2.4f, 8.8f * k);
            // the fist: a heavy block past the cuff
            box(pose, buffers, light, blocks, state, cx - 3.5f * k, 9.4f, -3.5f * k, 7.0f * k, 4.2f * k, 7.0f * k);
            // knuckle ridge: a row of stepped studs across the front of the fist
            float[] lift = {1.6f, 2.4f, 2.0f, 1.4f};
            float w = 7.0f * k / 4f;
            for (int i = 0; i < 4; i++) {
                box(pose, buffers, light, blocks, state, cx - 3.5f * k + w * i, 9.4f + 4.2f * k - 0.3f, -3.3f * k,
                        w * 0.92f, lift[i] * k * 1.3f, 6.6f * k);
            }
            // jagged spur along the back of the forearm and the thumb side
            box(pose, buffers, light, blocks, state, cx + (right ? -4.6f : 2.9f) * k, 3.6f, -1.2f * k, 1.7f * k, 5.0f, 2.4f * k);
            box(pose, buffers, light, blocks, state, cx - 1.6f * k, 6.0f, 2.8f * k, 3.2f * k, 3.4f, 1.2f * k);
        }
        pose.popPose();
    }

    private static void box(PoseStack pose, MultiBufferSource buffers, int light, BlockRenderDispatcher blocks,
                            BlockState state, float x, float y, float z, float sx, float sy, float sz) {
        pose.pushPose();
        pose.translate(x / 16f, y / 16f, z / 16f);
        pose.scale(sx / 16f, sy / 16f, sz / 16f);
        blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
