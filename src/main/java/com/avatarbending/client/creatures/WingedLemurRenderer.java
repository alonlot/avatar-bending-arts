package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.creatures.model.WingedLemurModel;
import com.avatarbending.entity.creatures.WingedLemurEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Renders the winged lemur (creatures spec 3.2). The model is built at twice a vanilla mob's
 * detail and drawn at {@link #MODEL_SCALE}; a fetched fruit is drawn in its mouth.
 */
public class WingedLemurRenderer extends MobRenderer<WingedLemurEntity, WingedLemurModel> {
    public static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/winged_lemur.png");
    /** Model units per rendered unit: the model is built at 2x detail. */
    public static final float MODEL_SCALE = 0.36f;

    public WingedLemurRenderer(EntityRendererProvider.Context context) {
        super(context, new WingedLemurModel(context.bakeLayer(CreatureClient.WINGED_LEMUR)), 0.3f);
        addLayer(new CarriedFruitLayer(this, context.getItemInHandRenderer()));
    }

    @Override
    public ResourceLocation getTextureLocation(WingedLemurEntity entity) {
        return TEXTURE;
    }

    /** Translucent, so the gliding membrane (about 60 % opaque in the texture) reads as a thin skin, not a solid sheet. */
    @Override
    protected net.minecraft.client.renderer.RenderType getRenderType(WingedLemurEntity entity, boolean bodyVisible,
                                                                     boolean translucent, boolean glowing) {
        if (bodyVisible && !translucent && !glowing) {
            return net.minecraft.client.renderer.RenderType.entityTranslucent(TEXTURE);
        }
        return super.getRenderType(entity, bodyVisible, translucent, glowing);
    }

    @Override
    protected void scale(WingedLemurEntity entity, PoseStack pose, float partialTick) {
        float s = MODEL_SCALE * (entity.isBaby() ? 0.6f : 1.0f);
        pose.scale(s, s, s);
        this.shadowRadius = entity.isBaby() ? 0.18f : 0.3f;
    }

    /** The fruit a fetching lemur carries, held in its mouth. */
    static final class CarriedFruitLayer extends RenderLayer<WingedLemurEntity, WingedLemurModel> {
        private final ItemInHandRenderer items;

        CarriedFruitLayer(RenderLayerParent<WingedLemurEntity, WingedLemurModel> parent, ItemInHandRenderer items) {
            super(parent);
            this.items = items;
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, WingedLemurEntity lemur,
                           float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                           float netHeadYaw, float headPitch) {
            ItemStack stack = lemur.carried();
            if (stack.isEmpty()) return;
            pose.pushPose();
            getParentModel().translateToMouth(pose);
            pose.scale(2.2f, 2.2f, 2.2f);
            pose.mulPose(Axis.XP.rotationDegrees(180f));
            items.renderItem(lemur, stack, ItemDisplayContext.GROUND, false, pose, buffers, light);
            pose.popPose();
        }
    }
}
