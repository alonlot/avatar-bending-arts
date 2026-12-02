package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.RockBindingConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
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

/**
 * Earth Gauntlet (#4): the rock sheathing the bender's fist, drawn ON the arm (so it follows the
 * Hung Gar clip's punch exactly, the arm part already carries playerAnimator's pose), with the
 * carried block's own model (P-15). The sheath grows over the fist in the first ticks of the
 * construct's life (the rock climbing out of the ground onto the hand) and is a big stone fist: a
 * thin tapering sleeve and a rounded, much bigger knuckle block with studs and a thumb nub (FistGeometry).
 */
public class EarthGauntletLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {
    private static final float GROW_TICKS = 5f;

    public EarthGauntletLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                       float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                       float netHeadYaw, float headPitch) {
        RockBindingConstruct rock = RockBindingConstruct.clientGauntletOn(player.getId());
        if (rock == null) return;
        BlockState state = ArmorRockLook.rock(rock.carried());
        if (state.getRenderShape() != RenderShape.MODEL) return;
        float grow = Math.min(1f, (rock.tickCount + partialTick) / GROW_TICKS);
        BlockRenderDispatcher blocks = Minecraft.getInstance().getBlockRenderer();
        PlayerModel<AbstractClientPlayer> model = getParentModel();
        sheath(pose, buffers, light, blocks, state, model.rightArm, true, grow);
        if (rock.shape() == RockBindingConstruct.Shape.GAUNTLETS) {
            sheath(pose, buffers, light, blocks, state, model.leftArm, false, grow);
        }
    }

    /**
     * Arm-local px, see {@link FistGeometry}: a tapering sleeve over the forearm and a big rounded knuckle
     * block past the wrist, pitched forward about the wrist so the chambered fist sits in front of the hip.
     */
    private static void sheath(PoseStack pose, MultiBufferSource buffers, int light, BlockRenderDispatcher blocks,
                               BlockState state, ModelPart arm, boolean right, float grow) {
        if (!arm.visible) return;
        pose.pushPose();
        arm.translateAndRotate(pose);
        float k = FistGeometry.grow(grow * GROW_TICKS, GROW_TICKS);
        float px = right ? -1f : 1f;
        for (ArmBox b : FistGeometry.sleeve(right)) draw(pose, buffers, light, blocks, state, b.scaledAbout(k, px, FistGeometry.WRIST_Y, 0f));
        pose.pushPose();
        pose.translate(0f, FistGeometry.WRIST_Y / 16f, 0f);
        pose.mulPose(Axis.XP.rotationDegrees(FistGeometry.FIST_PITCH_DEG));
        pose.translate(0f, -FistGeometry.WRIST_Y / 16f, 0f);
        BlockState accent = Blocks.ANDESITE.defaultBlockState();
        List<ArmBox> fist = FistGeometry.fist(right);
        for (int i = 0; i < fist.size(); i++) {
            draw(pose, buffers, light, blocks, FistGeometry.accent(i) ? accent : state,
                    fist.get(i).scaledAbout(k, px, FistGeometry.WRIST_Y, 0f));
        }
        pose.popPose();
        pose.popPose();
    }

    private static void draw(PoseStack pose, MultiBufferSource buffers, int light, BlockRenderDispatcher blocks,
                             BlockState state, ArmBox b) {
        box(pose, buffers, light, blocks, state, b.x(), b.y(), b.z(), b.sx(), b.sy(), b.sz());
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
