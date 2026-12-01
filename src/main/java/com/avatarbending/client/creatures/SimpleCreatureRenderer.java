package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;

/** A plain renderer for a creature with one texture; babies at half size. */
public class SimpleCreatureRenderer<T extends Mob, M extends EntityModel<T>> extends MobRenderer<T, M> {
    private final ResourceLocation texture;
    private final float adultShadow;

    public SimpleCreatureRenderer(EntityRendererProvider.Context context, M model, String species, float shadow) {
        super(context, model, shadow);
        this.texture = ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/" + species + ".png");
        this.adultShadow = shadow;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    protected void scale(T entity, PoseStack pose, float partialTick) {
        float s = entity.isBaby() ? 0.5f : 1.0f;
        pose.scale(s, s, s);
        shadowRadius = adultShadow * s;
    }
}
