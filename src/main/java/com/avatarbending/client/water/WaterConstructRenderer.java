package com.avatarbending.client.water;

import com.avatarbending.core.water.WaterPhase;
import com.avatarbending.entity.water.WaterConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;

/**
 * Master spec 5.4 construct tier: a frozen construct is drawn with the vanilla ice block model,
 * scaled to the synced size. Liquid and vapor constructs draw nothing here - the server streams
 * their water_drop particles through the sustained emitter (R-D7).
 */
public class WaterConstructRenderer<T extends WaterConstruct> extends EntityRenderer<T> {
    private final BlockRenderDispatcher blocks;

    public WaterConstructRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blocks = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0f;
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (entity.phase() == WaterPhase.ICE && entity.rendersAsBlock()) {
            float s = entity.size();
            pose.pushPose();
            pose.translate(-0.5 * s, 0.0, -0.5 * s);
            pose.scale(s, s, s);
            blocks.renderSingleBlock(Blocks.ICE.defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) { return InventoryMenu.BLOCK_ATLAS; }
}
