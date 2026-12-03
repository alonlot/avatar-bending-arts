package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.creatures.model.FlyingBisonCalfModel;
import com.avatarbending.client.creatures.model.FlyingBisonModel;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * Renders the flying bison (creatures spec 3.1). The saddle and reins are model parts shown when saddled.
 * A calf has its own model and texture (a baby's proportions are not the adult's scaled down).
 */
public class FlyingBisonRenderer extends MobRenderer<FlyingBisonEntity, EntityModel<FlyingBisonEntity>> {
    public static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/flying_bison.png");

    /** Calves carry no arrow: their own texture. */
    public static final ResourceLocation CALF_TEXTURE =
            ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/flying_bison_calf.png");

    /** The calf model is built at about twice the size it is drawn: body and head come to 1.3-1.4 blocks, about a block tall. */
    private static final float CALF_SCALE = 0.45f;

    private final EntityModel<FlyingBisonEntity> adultModel;
    private final EntityModel<FlyingBisonEntity> calfModel;

    public FlyingBisonRenderer(EntityRendererProvider.Context context) {
        super(context, new FlyingBisonModel(context.bakeLayer(CreatureClient.FLYING_BISON)), 2.0f);
        this.adultModel = this.model;
        this.calfModel = new FlyingBisonCalfModel(context.bakeLayer(CreatureClient.FLYING_BISON_CALF));
    }

    @Override
    public void render(FlyingBisonEntity entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        this.model = entity.isBaby() ? calfModel : adultModel;
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingBisonEntity entity) {
        return entity.isBaby() ? CALF_TEXTURE : TEXTURE;
    }

    @Override
    protected void scale(FlyingBisonEntity entity, PoseStack pose, float partialTick) {
        if (entity.isBaby()) {
            pose.scale(CALF_SCALE, CALF_SCALE, CALF_SCALE);
            this.shadowRadius = 0.7f;
        } else {
            this.shadowRadius = 2.0f;
        }
    }
}
