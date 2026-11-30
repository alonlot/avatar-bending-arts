package com.avatarbending.client.creatures;

import com.avatarbending.AvatarBending;
import com.avatarbending.client.creatures.model.BadgermoleModel;
import com.avatarbending.entity.creatures.BadgermoleEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/** Renders the badgermole (creatures spec 3.3). The saddle is a model part shown when saddled. */
public class BadgermoleRenderer extends MobRenderer<BadgermoleEntity, BadgermoleModel> {
    public static final ResourceLocation TEXTURE =
            ResourceLocation.tryBuild(AvatarBending.MODID, "textures/entity/creatures/badgermole.png");

    public BadgermoleRenderer(EntityRendererProvider.Context context) {
        super(context, new BadgermoleModel(context.bakeLayer(CreatureClient.BADGERMOLE)), 1.6f);
    }

    @Override
    public ResourceLocation getTextureLocation(BadgermoleEntity entity) {
        return TEXTURE;
    }
}
