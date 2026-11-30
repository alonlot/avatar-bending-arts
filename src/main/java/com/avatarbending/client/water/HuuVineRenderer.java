package com.avatarbending.client.water;

import com.avatarbending.AvatarBending;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.IronGolem;

/**
 * Ruling P-8: Huu's vine construct is the vanilla iron-golem model wearing an original
 * moss-and-vine texture ({@code build_scripts/water/gen_huu_vine_texture.py}).
 */
public class HuuVineRenderer extends IronGolemRenderer {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(AvatarBending.MODID, "textures/entity/water/huu_vine.png");

    public HuuVineRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public ResourceLocation getTextureLocation(IronGolem entity) { return TEXTURE; }
}
