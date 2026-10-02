package com.avatarbending.ability.fire;

import com.avatarbending.primitive.BlockEditBudget;
import com.avatarbending.primitive.FireWorldEdit;
import com.avatarbending.entity.fire.FireProjectileConstruct;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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

    /**
     * The air block resting on the ground near {@code at}: {@code at} itself, the block above it
     * (the ring point is inside a slab or a step), or the block below it (a one block dip), taking
     * the first that is air with something under it. Null when there is no such block.
     */
    static BlockPos groundSpot(ServerLevel level, BlockPos at) {
        for (BlockPos pos : new BlockPos[] {at, at.above(), at.below()}) {
            if (level.getBlockState(pos).isAir() && !level.getBlockState(pos.below()).isAir()) return pos;
        }
        return null;
    }

    /**
     * Leaves fire on the ground in a ring of {@code radius} around {@code centre}
     * ({@link LegFormsMath#BOMB_RING_POINTS} points), through {@link FireWorldEdit#ignite}: vetoable
     * via Forge's place event with {@code player} as the actor, never a block entity, no drops,
     * and capped by a budget of {@link LegFormsMath#BOMB_BLOCK_BUDGET}. Each fire reports the face
     * it really rests against (the floor under it), not a hard-coded UP. A spot with no cover-free
     * line from {@code from} (the blast origin: a wall or pillar between them) is skipped, the same
     * rule {@link #canReach} applies to the hurt test: fire must not appear behind a wall the blast
     * cannot hit through (the Blazing Ring fix, commit c6ac4b8).
     */
    static void igniteRing(ServerLevel level, ServerPlayer player, Vec3 centre, Vec3 from, double radius) {
        BlockEditBudget budget = new BlockEditBudget(LegFormsMath.BOMB_BLOCK_BUDGET);
        for (double[] p : LegFormsMath.ringPoints(centre.x, centre.z, radius, LegFormsMath.BOMB_RING_POINTS)) {
            BlockPos spot = groundSpot(level, BlockPos.containing(p[0], centre.y, p[1]));
            if (spot == null) continue;
            if (!clear(level, player, from, Vec3.atCenterOf(spot))) continue; // behind cover
            Direction face = FireProjectileConstruct.supportFace(level, spot, Direction.UP);
            FireWorldEdit.ignite(level, player, spot, face, budget);
        }
    }
}
