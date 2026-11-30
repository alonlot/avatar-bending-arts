package com.avatarbending.client.water;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Plan 2B Task 6: a thrown weapon drawn as its own 3D item model, lying nearly flat, turned to its
 * line of flight and spinning in its plane every frame (the boomerang's whirl, the flower star's
 * spin). The item model is the extruded icon, so the flying object is the item the player threw.
 */
public class SpinningThrownRenderer<T extends Entity & ItemSupplier> extends EntityRenderer<T> {
    private final ItemRenderer items;
    private final float scale;
    private final float degreesPerTick;
    private final float tiltDegrees;

    /**
     * @param scale          size of the item model (1 = an item frame's item)
     * @param degreesPerTick spin speed
     * @param tiltDegrees    how far the spinning disc leans up from horizontal, so it reads from the side
     */
    public SpinningThrownRenderer(EntityRendererProvider.Context ctx, float scale, float degreesPerTick, float tiltDegrees) {
        super(ctx);
        this.items = ctx.getItemRenderer();
        this.scale = scale;
        this.degreesPerTick = degreesPerTick;
        this.tiltDegrees = tiltDegrees;
        this.shadowRadius = 0.15f;
    }

    @Override
    public void render(T entity, float yaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        // like ThrownItemRenderer: not in the thrower's face on the first two ticks
        if (entity.tickCount < 2 && entityRenderDispatcher.camera.getEntity().distanceToSqr(entity) < 12.25) return;
        pose.pushPose();
        pose.translate(0.0, entity.getBbHeight() * 0.5, 0.0);
        // projectile yaw is atan2(dx, dz): rotating local +z by it points +z along the flight
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTicks, entity.yRotO, entity.getYRot())));
        // lay the model down, leading edge low: its lit face looks up and back at the thrower
        pose.mulPose(Axis.XP.rotationDegrees(-(90.0f + tiltDegrees)));
        pose.mulPose(Axis.ZP.rotationDegrees((entity.tickCount + partialTicks) * degreesPerTick)); // spin in its plane
        pose.scale(scale, scale, scale);
        items.renderStatic(entity.getItem(), ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTicks, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
