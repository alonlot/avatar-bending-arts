package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.creatures.model.FlyingBisonModel;
import com.avatarbending.entity.creatures.FlyingBisonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Renders the flying bison (creatures spec 3.1). The saddle and reins are model parts shown when saddled. */
public class FlyingBisonRenderer extends MobRenderer<FlyingBisonEntity, FlyingBisonModel> {
    public static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/flying_bison.png");

    /** Calves carry no arrow: their own texture. */
    public static final ResourceLocation CALF_TEXTURE =
            ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/flying_bison_calf.png");

    public FlyingBisonRenderer(EntityRendererProvider.Context context) {
        super(context, new FlyingBisonModel(context.bakeLayer(CreatureClient.FLYING_BISON)), 2.0f);
    }

    @Override
    public ResourceLocation getTextureLocation(FlyingBisonEntity entity) {
        return entity.isBaby() ? CALF_TEXTURE : TEXTURE;
    }

    @Override
    protected void scale(FlyingBisonEntity entity, PoseStack pose, float partialTick) {
        if (entity.isBaby()) {
            pose.scale(0.42f, 0.42f, 0.42f);
            this.shadowRadius = 0.85f;
        } else {
            this.shadowRadius = 2.0f;
        }
    }
}
