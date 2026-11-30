package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.EarthBlockConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * P-15: a construct is drawn with its carried block's own baked model, scaled to the entity's
 * box (times its synced draw scale), so a granite rock thrown from a granite hillside keeps
 * granite's texture and light (earth spec 2). A rock in flight or a gathering chunk tumbles
 * slowly about its centre, which reads as mass rather than a sliding cube. A dust-stepping
 * platform additionally draws a thin pillar beneath it.
 */
public class EarthBlockConstructRenderer extends EntityRenderer<EarthBlockConstruct> {
    /** Degrees per tick a thrown rock turns over. Slow: heavy things tumble slowly. */
    private static final float TUMBLE_DEG_PER_TICK = 9f;

    private final BlockRenderDispatcher blocks;

    public EarthBlockConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.4f;
    }

    @Override
    public void render(EarthBlockConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState state = entity.carried();
        if (state.getRenderShape() == RenderShape.MODEL) {
            float w = entity.getBbWidth();
            float h = entity.getBbHeight();
            float s = w * entity.renderScale();
            EarthBlockConstruct.Mode mode = entity.mode();
            pose.pushPose();
            pose.translate(0.0, h / 2.0, 0.0);
            if (mode == EarthBlockConstruct.Mode.FLY || mode == EarthBlockConstruct.Mode.CONVERGE) {
                float turn = (entity.tickCount + partialTick) * TUMBLE_DEG_PER_TICK;
                // A per-entity phase so two rocks thrown together do not turn in lockstep.
                float phase = (entity.getId() * 37) % 360;
                pose.mulPose(Axis.XP.rotationDegrees(turn + phase));
                pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin((turn + phase) * Mth.DEG_TO_RAD) * 20f));
            } else if (mode == EarthBlockConstruct.Mode.HELD) {
                // Ground between two palms: a slow grinding twist with a fine tremor.
                float t = entity.tickCount + partialTick;
                pose.mulPose(Axis.YP.rotationDegrees(Mth.sin(t * 0.21f) * 14f));
                pose.mulPose(Axis.XP.rotationDegrees(Mth.sin(t * 1.9f) * 2.5f));
            }
            pose.translate(-s / 2.0, -s / 2.0, -s / 2.0);
            pose.scale(s, s, s);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            if (mode == EarthBlockConstruct.Mode.PLATFORM) {
                float pw = w * 0.4f;
                pose.pushPose();
                pose.translate(-pw / 2.0, -2.0, -pw / 2.0);
                pose.scale(pw, 2.0f, pw);
                blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
                pose.popPose();
            }
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(EarthBlockConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
