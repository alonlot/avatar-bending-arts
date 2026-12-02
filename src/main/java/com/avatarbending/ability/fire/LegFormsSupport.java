package com.avatarbending.ability.fire;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The Minecraft-aware helpers the four Leg Forms abilities share (package-private; the pure
 * numbers are in {@link LegFormsMath}). Kept next to the abilities rather than in
 * {@code primitive/} so Leg Forms touches no shared file.
 */
final class LegFormsSupport {

    private LegFormsSupport() {}

    /** A rider's own mount (or a boat's other passengers) is never kicked by its own rider. */
    static boolean sharesVehicleWith(ServerPlayer player, Entity other) {
        return other == player.getRootVehicle() || player.isPassengerOfSameVehicle(other);
    }

    /**
     * Whether {@code from} can reach the target: a collider block clip from {@code from} to the
     * centre of its box, or to its own eyes, must not hit anything first (an area kick does not
     * pass through walls: the same rule as Fire Blade, Blazing Ring and {@code Targeting.cone}).
     */
    static boolean canReach(ServerLevel level, ServerPlayer player, Vec3 from, LivingEntity target) {
        return clear(level, player, from, target.getBoundingBox().getCenter())
                || clear(level, player, from, target.getEyePosition());
    }

    private static boolean clear(ServerLevel level, ServerPlayer player, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return hit.getType() == HitResult.Type.MISS;
    }

    /**
     * Adds {@code push} ({x, y, z}) to a struck creature's velocity and flags it so a PLAYER target
     * actually receives it (a server player only gets velocity when {@code hurtMarked}). Called
     * only for hits that landed ({@code hurt} returned true).
     */
    static void shove(LivingEntity target, double[] push) {
        target.setDeltaMovement(target.getDeltaMovement().add(push[0], push[1], push[2]));
        target.hurtMarked = true;
    }

    static double resistanceOf(LivingEntity target) {
        return target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
    }
}
