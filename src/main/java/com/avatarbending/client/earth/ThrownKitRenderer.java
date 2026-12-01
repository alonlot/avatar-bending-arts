package com.avatarbending.client.earth;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.ItemDisplayContext;

/**
 * Draws a thrown piece of Plan 3D kit with its own 3D hand model (the {@code separate_transforms}
 * base, picked by {@link ItemDisplayContext#NONE}), spinning in flight instead of the flat
 * billboard sprite of {@code ThrownItemRenderer}:
 * <ul>
 *   <li>{@link Spin#FLAT}: the war fan whirls flat about the vertical axis like a discus;</li>
 *   <li>{@link Spin#TUMBLE}: the surveyors' chains turn end over end along the line of flight,
 *       the two weights swinging round the middle like a bola.</li>
 * </ul>
 */
public class ThrownKitRenderer<T extends Entity & ItemSupplier> extends EntityRenderer<T> {
    public enum Spin { FLAT, TUMBLE }

    /** Degrees a flat-spinning fan is banked off the horizontal, so its face shows in flight. */
    private static final float TILT = 28f;

    private final ItemRenderer items;
    private final Spin spin;
    private final float scale;
    private final float degreesPerTick;

    public ThrownKitRenderer(EntityRendererProvider.Context context, Spin spin, float scale, float degreesPerTick) {
        super(context);
        this.items = context.getItemRenderer();
        this.spin = spin;
        this.scale = scale;
        this.degreesPerTick = degreesPerTick;
        this.shadowRadius = 0.15f;
    }

    public static <T extends Entity & ItemSupplier> EntityRendererProvider<T> of(Spin spin, float scale, float degreesPerTick) {
        return ctx -> new ThrownKitRenderer<>(ctx, spin, scale, degreesPerTick);
    }

    @Override
    public void render(T entity, float entityYaw, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light) {
        if (entity.tickCount < 2 && entityRenderDispatcher.camera.getEntity().distanceToSqr(entity) < 12.25) return;
        float age = entity.tickCount + partialTicks;
        float yaw = Mth.lerp(partialTicks, entity.yRotO, entity.getYRot());
        pose.pushPose();
        pose.translate(0.0, entity.getBbHeight() / 2.0, 0.0);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        if (spin == Spin.FLAT) {
            pose.mulPose(Axis.XP.rotationDegrees(90f - TILT));          // face up, banked like a discus
            pose.mulPose(Axis.ZP.rotationDegrees(-age * degreesPerTick));
        } else {
            pose.mulPose(Axis.XP.rotationDegrees(age * degreesPerTick)); // end over end
        }
        pose.scale(scale, scale, scale);
        items.renderStatic(entity.getItem(), ItemDisplayContext.NONE, light, OverlayTexture.NO_OVERLAY,
                pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, entityYaw, partialTicks, pose, buffers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(T entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
