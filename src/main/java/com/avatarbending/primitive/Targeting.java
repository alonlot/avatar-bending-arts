package com.avatarbending.primitive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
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
        Vec3 end = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);

        LivingEntity best = null;
        double bestDist = range * range;
        List<Entity> candidates = player.level().getEntities(player, box,
                e -> e instanceof LivingEntity && e.isAlive() && e.isPickable());

        for (Entity e : candidates) {
            AABB hit = e.getBoundingBox().inflate(0.3);
            var clip = hit.clip(eye, end);
            if (clip.isEmpty()) continue;
            double d = eye.distanceToSqr(clip.get());
            if (d < bestDist) {
                bestDist = d;
                best = (LivingEntity) e;
            }
        }
        return best;
    }

    /** The point the player is looking at, stopping at blocks, at most {@code range} away. */
    public static Vec3 lookPoint(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        var hit = player.level().clip(new net.minecraft.world.level.ClipContext(
                eye, end,
                net.minecraft.world.level.ClipContext.Block.COLLIDER,
                net.minecraft.world.level.ClipContext.Fluid.NONE,
                player));
        return hit.getLocation();
    }
}
