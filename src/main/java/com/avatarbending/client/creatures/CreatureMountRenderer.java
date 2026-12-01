package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.creatures.model.CreatureMountModel;
import com.avatarbending.entity.creatures.CreatureMount;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Renderer shared by the horse-rules mounts: one texture per species, foals at half size. */
public class CreatureMountRenderer<T extends CreatureMount> extends MobRenderer<T, CreatureMountModel<T>> {
    private final ResourceLocation texture;
    private final float adultShadow;

    public CreatureMountRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer,
                                 CreatureMountModel.Anims anims, String species, float shadow) {
        super(context, new CreatureMountModel<>(context.bakeLayer(layer), anims), shadow);
        this.texture = ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/" + species + ".png");
        this.adultShadow = shadow;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        if (entity.isBaby()) {
            pose.scale(0.5f, 0.5f, 0.5f);
            shadowRadius = adultShadow * 0.5f;
        } else {
            shadowRadius = adultShadow;
        }
    }
}
