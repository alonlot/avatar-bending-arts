package com.avatarbending.client.earth;

import com.avatarbending.entity.earth.DustCloudConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** A dust cloud is seen only through its server-sent dust (DustCloudVfx): the entity draws nothing. */
public class DustCloudRenderer extends EntityRenderer<DustCloudConstruct> {
    public DustCloudRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public void render(DustCloudConstruct entity, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        // Deliberately nothing: the cloud IS its dust.
    }

    @Override
    public ResourceLocation getTextureLocation(DustCloudConstruct entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
