package com.avatarbending.client;

import com.avatarbending.client.vfx.MeshEffects;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * The entity renderer of every bending construct (VFX engine upgrade; replaces the old
 * {@code NoopRenderer}). A construct's look is still declared server-side as data - the
 * {@code VfxSpec.Mesh}es of the sustained effect anchored to it (ruling V-1) - and this renderer
 * draws that geometry at the entity's interpolated position: a fireball's layered body and comet
 * tail, a spinning blade disc, a shield dome or wall, a lightning bolt, a breath cone. Culling uses
 * the meshes' real extent, not the construct's tiny hit box, so a wide shield never pops out at the
 * screen edge, and the render distance is the effect's, not a pebble's.
 */
public class ConstructVfxRenderer<T extends Entity> extends EntityRenderer<T> {

    private static final ResourceLocation NONE = new ResourceLocation("minecraft", "textures/misc/white.png");
    /** Beyond this many blocks a construct's meshes are not drawn (particles still are). */
    private static final double MAX_DISTANCE = 160.0;

    public ConstructVfxRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double camX, double camY, double camZ) {
        if (!MeshEffects.hasAnchored(entity.getId())) return false;
        if (entity.distanceToSqr(camX, camY, camZ) > MAX_DISTANCE * MAX_DISTANCE) return false;
        double extent = MeshEffects.anchoredExtent(entity.getId());
        return frustum.isVisible(entity.getBoundingBox().inflate(extent + 0.5));
    }

    @Override
    public void render(T entity, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffer, int light) {
        Vec3 p = entity.getPosition(partialTicks);
        MeshEffects.renderAnchored(entity.getId(), p.x, p.y, p.z, partialTicks);
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return NONE;
    }
}
