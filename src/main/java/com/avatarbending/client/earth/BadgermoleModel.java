package com.avatarbending.client.earth;

import com.avatarbending.AvatarBending;
import com.avatarbending.entity.earth.BadgermoleEntity;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/**
 * Resource locations of the badgermole's geo model, texture and animations, all written by
 * build_scripts/earth/generate_badgermole_assets.py.
 */
public class BadgermoleModel extends GeoModel<BadgermoleEntity> {
    private static final ResourceLocation MODEL = new ResourceLocation(AvatarBending.MODID, "geo/entity/badgermole.geo.json");
    private static final ResourceLocation TEXTURE = new ResourceLocation(AvatarBending.MODID, "textures/entity/badgermole.png");
    private static final ResourceLocation ANIMATIONS = new ResourceLocation(AvatarBending.MODID, "animations/entity/badgermole.animation.json");

    @Override
    public ResourceLocation getModelResource(BadgermoleEntity animatable) { return MODEL; }

    @Override
    public ResourceLocation getTextureResource(BadgermoleEntity animatable) { return TEXTURE; }

    @Override
    public ResourceLocation getAnimationResource(BadgermoleEntity animatable) { return ANIMATIONS; }
}
