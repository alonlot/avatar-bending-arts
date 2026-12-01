package com.avatarbending.client.water;

import com.avatarbending.entity.water.TangleMineEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Plan 2B Task 7: the tangle mine drawn as its own 3D item model (the netted, kelp-hung bundle of
 * models/item/tangle_mine_3d.json), bobbing and turning slowly on the water. Bob and sway are
 * visual only; the entity's box rides at {@link TangleMineEntity#FLOAT_DEPTH}.
 */
public class TangleMineRenderer extends EntityRenderer<TangleMineEntity> {
    private static final float SCALE = 1.0f;
    private final ItemRenderer items;

    public TangleMineRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.items = ctx.getItemRenderer();
        this.shadowRadius = 0.3f;
    }

    @Override
    public void render(TangleMineEntity mine, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = mine.tickCount + partialTicks + (mine.getId() % 37) * 3.1f;
        pose.pushPose();
        // the model's bundle spans y 0..1 of a block (centred at 0.5): sit its middle on the box centre
        pose.translate(0.0, mine.getBbHeight() * 0.5 + 0.04f * Mth.sin(t * 0.12f), 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(mine.getYRot() + t * 0.6f));
        pose.mulPose(Axis.XP.rotationDegrees(4.0f * Mth.sin(t * 0.09f)));
        pose.mulPose(Axis.ZP.rotationDegrees(3.0f * Mth.cos(t * 0.07f)));
        pose.scale(SCALE, SCALE, SCALE);
        items.renderStatic(mine.getItem(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, mine.level(), mine.getId());
        pose.popPose();
        super.render(mine, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(TangleMineEntity mine) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
