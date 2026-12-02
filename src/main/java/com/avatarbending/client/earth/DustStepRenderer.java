package com.avatarbending.client.earth;

import com.avatarbending.core.earth.DustCloudLookMath;
import com.avatarbending.entity.earth.DustStepConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/**
 * P-15: a dust-stepping pillar drawn with its block's own model - a thin square column from the
 * ground up to the foot, with a slightly wider cap the foot lands on. It shoots up, stands and sinks
 * ({@link DustStepConstruct#extent}): the column is drawn from its base to {@code extent * height}.
 */
public class DustStepRenderer extends EntityRenderer<DustStepConstruct> {
    static final float COLUMN = DustCloudLookMath.PILLAR_WIDTH;
    static final float CAP = DustCloudLookMath.PILLAR_CAP;
    static final float CAP_THICK = DustCloudLookMath.PILLAR_CAP_THICK;

    private final BlockRenderDispatcher blocks;

    public DustStepRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0f;
    }

    @Override
    public void render(DustStepConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        BlockState state = entity.carried();
        float up = DustStepConstruct.extent(entity.tickCount + partialTick) * entity.height();
        if (state.getRenderShape() == RenderShape.MODEL && up > 0.02f) {
            float column = Math.max(0.01f, up - CAP_THICK);
            pose.pushPose();
            pose.translate(-COLUMN / 2.0, 0.0, -COLUMN / 2.0);
            pose.scale(COLUMN, column, COLUMN);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            pose.pushPose();
            pose.translate(-CAP / 2.0, up - CAP_THICK, -CAP / 2.0);
            pose.scale(CAP, CAP_THICK, CAP);
            blocks.renderSingleBlock(state, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(DustStepConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
