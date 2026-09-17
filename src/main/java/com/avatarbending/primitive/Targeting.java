package com.avatarbending.primitive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Shared aiming helpers. Every ability targets through this, so aiming behaves consistently. */
public final class Targeting {
    private Targeting() {}

    /** The first living entity on the player's look vector within {@code range}, or null. */
    @Nullable
    public static LivingEntity raycastEntity(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 lineEnd = eye.add(look.scale(range));

        // Stop the ray at the first solid block, so nothing behind cover can be hit.
        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eye, lineEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 end = blockHit.getType() == HitResult.Type.MISS ? lineEnd : blockHit.getLocation();
        double limitSq = eye.distanceToSqr(end);

        AABB box = player.getBoundingBox().expandTowards(end.subtract(eye)).inflate(1.0);

        LivingEntity best = null;
        double bestDist = limitSq;
        List<Entity> candidates = player.level().getEntities(player, box,
                e -> e instanceof LivingEntity && e.isAlive() && e.isPickable());

        for (Entity e : candidates) {
            AABB hit = e.getBoundingBox().inflate(0.3);
            var clip = hit.clip(eye, end);
            if (clip.isEmpty()) continue;
            double d = eye.distanceToSqr(clip.get());
            if (d <= limitSq && d < bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    /**
     * The full block-clip result along the player's look vector, stopping at blocks, at most
     * {@code range} away. Callers that need to know which face was hit (to seed a position on
     * the correct side of it - see {@code FireFists#igniteAt}) must use this instead of
     * {@link #lookPoint}, which throws that information away.
     */
    public static BlockHitResult lookBlock(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        return player.level().clip(new ClipContext(
                eye, end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player));
    }

    /** The point the player is looking at, stopping at blocks, at most {@code range} away. */
    public static Vec3 lookPoint(Player player, double range) {
        return lookBlock(player, range).getLocation();
    }
}
