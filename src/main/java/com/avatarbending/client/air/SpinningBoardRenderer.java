package com.avatarbending.client.air;

import com.avatarbending.block.air.entity.SpinningBoard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;

/** Draws a SpinningBoard: a thin textured box along local X, turned to the entity's angle. */
public class SpinningBoardRenderer<T extends BlockEntity & SpinningBoard> implements BlockEntityRenderer<T> {
    private static final float HALF_THICKNESS = 0.0625f;

    public SpinningBoardRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.5, be.boardBaseY(), 0.5);
        // local +X -> world (cos a, 0, sin a): rotating about +Y by -a does exactly that
        pose.mulPose(Axis.YP.rotation(-be.renderAngle(partialTick)));
        var vc = buffers.getBuffer(RenderType.entityCutoutNoCull(be.boardTexture()));
        float hw = be.boardHalfWidth();
        AirQuads.box(vc, pose.last(), -hw, 0f, -HALF_THICKNESS, hw, be.boardHeight(), HALF_THICKNESS,
                255, 255, 255, 255, light, overlay);
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(T be) { return true; }
}
