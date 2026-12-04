package com.avatarbending.client.air;

import com.avatarbending.ability.air.AirLook;
import com.avatarbending.client.vfx.MeshEffects;
import com.avatarbending.client.vfx.WindPainter;
import com.avatarbending.entity.air.AirProjectileConstruct;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * The body of a travelling air current (Air Blast's packet, a ball of air, a swipe's crescent, a
 * blade, a pressure-point bullet), on the VFX toolkit: {@link AirLook#currentBody} decides the
 * shape from the current's synced shape, power, half-width and heading, and {@link WindPainter}
 * draws it as wind (spinning band shell and swirl for a ball, a textured wind blade for a crescent)
 * from the very first frame - a blast packet lives three or four ticks, too short to wait for an
 * effect packet. Whatever the current's anchored effect adds as meshes is drawn too
 * ({@link MeshEffects#renderAnchored}); its particles and trail ribbon arrive through the VFX seam.
 */
final class AirCurrentRenderer extends EntityRenderer<AirProjectileConstruct> {
    private static final ResourceLocation NONE = new ResourceLocation("minecraft", "textures/misc/white.png");
    /** Where each current was first drawn: its tail never reaches back past where it came from. */
    private static final Map<AirProjectileConstruct, Vec3> FIRST_SEEN = new WeakHashMap<>();

    AirCurrentRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0f;
    }

    @Override
    public ResourceLocation getTextureLocation(AirProjectileConstruct entity) { return NONE; }

    @Override
    public boolean shouldRender(AirProjectileConstruct entity, Frustum frustum, double camX, double camY, double camZ) {
        if (entity.distanceToSqr(camX, camY, camZ) > 128 * 128) return false;
        return frustum.isVisible(entity.getBoundingBox().inflate(3.0));
    }

    @Override
    public void render(AirProjectileConstruct entity, float entityYaw, float partialTicks, PoseStack pose,
                       MultiBufferSource buffers, int packedLight) {
        Vec3 here = entity.getPosition(partialTicks);
        Vec3 first = FIRST_SEEN.computeIfAbsent(entity, e -> here);
        float travelled = (float) here.distanceTo(first);
        var body = AirLook.currentBody(entity.lookShape(), Mth.clamp(entity.lookPower(), 0f, 1f), entity.lookHalfWidth(),
                heading(entity), travelled);
        float fadeIn = Math.min(1f, (entity.tickCount + partialTicks + 1f) / 2f);
        var shift = AirLook.bodyShift(entity.lookShape(), heading(entity), travelled);
        boolean blade = entity.lookShape() == com.avatarbending.entity.air.AirProjectileConstruct.Shape.BLADE;
        boolean swipe = entity.lookShape() == com.avatarbending.entity.air.AirProjectileConstruct.Shape.CRESCENT;
        if (swipe) { // the swipe is a fan of thin strokes spanning its hit width (fight feel 2.4)
            for (var stroke : AirLook.swipeFan(heading(entity), entity.lookHalfWidth(), Mth.clamp(entity.lookPower(), 0f, 1f))) {
                var sm = stroke.mesh(); // bold pale body with a white edge, like the hand blade: reads at recorder distance
                WindPainter.paintBlade(sm, here.x + sm.origin().x, here.y + sm.origin().y, here.z + sm.origin().z, fadeIn);
            }
        } else if (!blade) { // a blade is ONE bold crescent (fight feel 2.4): its thin razor twin would be a second stacked arc
            WindPainter.paintNow(body, here.x + shift.x, here.y + shift.y, here.z + shift.z, partialTicks, entity.getId() * 7919L, fadeIn);
        }
        if (blade) {
            var bold = AirLook.bladeBody(heading(entity), entity.lookHalfWidth() > 0.8f);
            WindPainter.paintBlade(bold, here.x + bold.origin().x, here.y + bold.origin().y, here.z + bold.origin().z, fadeIn);
        }
        for (var shell : AirLook.carryShell(entity.lookShape(), entity.lookHalfWidth(), heading(entity))) {
            WindPainter.paintNow(shell, here.x, here.y, here.z, partialTicks, entity.getId() * 104729L, fadeIn);
        }
        MeshEffects.renderAnchored(entity.getId(), here.x, here.y, here.z, partialTicks);
        super.render(entity, entityYaw, partialTicks, pose, buffers, packedLight);
    }

    /** The current's heading from its motion, else its synced rotation (yRot = atan2(x, z), xRot = atan2(y, h)). */
    private static Vec3 heading(AirProjectileConstruct e) {
        Vec3 dm = e.getDeltaMovement();
        if (dm.lengthSqr() > 1e-4) return dm.normalize();
        double yaw = Math.toRadians(e.getYRot()), pitch = Math.toRadians(e.getXRot());
        return new Vec3(Math.sin(yaw) * Math.cos(pitch), Math.sin(pitch), Math.cos(yaw) * Math.cos(pitch));
    }
}
