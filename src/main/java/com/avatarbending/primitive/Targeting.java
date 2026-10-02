package com.avatarbending.primitive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Comparator;
import java.util.List;

/**
 * Shared aiming helpers. Every ability targets through this, so aiming behaves consistently.
 * Master spec 5.2 names six primitives - {@link #raycastEntity}, {@link #raycastBlock},
 * {@link #cone}, {@link #sphere}, {@link #surfacePick} and {@link #tether} - and all six live
 * here. The geometry behind cone/sphere/tether is in the pure {@link TargetingMath} (unit
 * tested); this class only adapts Minecraft entities, levels and block clips to it.
 *
 * <p>Hit-face rule (Plan 1D Amendment 2): anything that resolves a block position from a ray
 * uses {@code hit.getBlockPos().relative(hit.getDirection())}, never
 * {@code BlockPos.containing(hit.getLocation())} - the hit location sits exactly on the face,
 * so flooring it lands INSIDE the hit block for +X/+Y/+Z rays.
 */
public final class Targeting {
    private Targeting() {}

    /** The first living entity on the player's look vector within {@code range}, or null. */
    @Nullable
    public static LivingEntity raycastEntity(Player player, double range) {
        return raycastEntity(player, range, e -> true);
    }

    /**
     * {@link #raycastEntity(Player, double)} that also skips every entity {@code accept} rejects
     * (such an entity does not block the ray either, so what stands behind it can still be hit):
     * e.g. the player's own mount and its other passengers.
     */
    @Nullable
    public static LivingEntity raycastEntity(Player player, double range,
                                             java.util.function.Predicate<LivingEntity> accept) {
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
                e -> e instanceof LivingEntity living && e.isAlive() && e.isPickable() && accept.test(living));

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
     * Spec 5.2's {@code raycastBlock}: the full block-clip result along the player's look
     * vector, stopping at the first collidable block (fluids ignored), at most {@code range}
     * away. On a miss the result's type is {@link HitResult.Type#MISS} and its location is the
     * range end point. Callers that need to know which face was hit (to seed a position on the
     * correct side of it) must use this - or {@link #surfacePick} - instead of
     * {@link #lookPoint}, which throws that information away.
     */
    public static BlockHitResult raycastBlock(Player player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(range));
        return player.level().clip(new ClipContext(
                eye, end,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player));
    }

    /** Pre-spec name for {@link #raycastBlock}; kept so existing callers (FireFists) keep working. */
    public static BlockHitResult lookBlock(Player player, double range) {
        return raycastBlock(player, range);
    }

    /** The point the player is looking at, stopping at blocks, at most {@code range} away. */
    public static Vec3 lookPoint(Player player, double range) {
        return raycastBlock(player, range).getLocation();
    }

    /**
     * Every living entity whose bounding-box centre lies inside the cone from the player's eye
     * along the look vector, out to {@code range} with the given half-angle (both inclusive,
     * see {@link TargetingMath#inCone}), AND that the eye can see: a block clip from the eye to
     * the entity's centre must not hit anything first - the same no-hitting-through-cover rule
     * as {@link #raycastEntity}. Excludes the caster, dead entities and spectators. Sorted
     * nearest first. Consumers: Fire Breathing, the widened Fire Stream.
     */
    public static List<LivingEntity> cone(Player player, double range, double halfAngleDegrees) {
        if (!(range >= 0.0) || !Double.isFinite(range)) return List.of();
        Level level = player.level();
        Vec3 eye = player.getEyePosition();
        TargetingMath.Vec apex = vec(eye);
        TargetingMath.Vec axis = vec(player.getLookAngle());
        AABB search = new AABB(eye, eye).inflate(range);

        return level.getEntitiesOfClass(LivingEntity.class, search,
                        e -> e != player && e.isAlive() && !e.isSpectator())
                .stream()
                .filter(e -> TargetingMath.inCone(apex, axis,
                        vec(e.getBoundingBox().getCenter()), range, halfAngleDegrees))
                .filter(e -> hasLineOfSight(level, player, eye, e.getBoundingBox().getCenter()))
                .sorted(Comparator.comparingDouble(
                        (LivingEntity e) -> e.getBoundingBox().getCenter().distanceToSqr(eye)))
                .toList();
    }

    /**
     * Every living entity any part of whose bounding box is within {@code radius} of
     * {@code centre} (distance to the box, not to the entity's centre: a large mob whose flank
     * is inside the ring is hit - see {@link TargetingMath#boxInSphere}). Excludes
     * {@code exclude} (normally the caster), dead entities and spectators. No line-of-sight
     * test: an area effect fills its volume; a caller that wants cover to matter must clip
     * itself. Sorted nearest first. Consumer: Blazing Ring's area damage.
     */
    public static List<LivingEntity> sphere(Level level, Vec3 centre, double radius,
                                            @Nullable Entity exclude) {
        if (!(radius >= 0.0) || !Double.isFinite(radius)) return List.of();
        TargetingMath.Vec c = vec(centre);
        AABB search = new AABB(centre, centre).inflate(radius);
        return level.getEntitiesOfClass(LivingEntity.class, search,
                        e -> e != exclude && e.isAlive() && !e.isSpectator())
                .stream()
                .filter(e -> TargetingMath.boxInSphere(c, radius, e.getBoundingBox().minX,
                        e.getBoundingBox().minY, e.getBoundingBox().minZ, e.getBoundingBox().maxX,
                        e.getBoundingBox().maxY, e.getBoundingBox().maxZ))
                .sorted(Comparator.comparingDouble((LivingEntity e) -> distanceSqToBox(c, e)))
                .toList();
    }

    /**
     * A placement spot on a surface the player is looking at.
     *
     * @param surface  the block the look ray hit
     * @param face     the face of {@code surface} that was hit - pass this as the edit's face
     *                 to {@link FireWorldEdit} (Forge derives {@code placedAgainst} from it)
     * @param adjacent the position touching that face, {@code surface.relative(face)} - the air
     *                 pocket the ray came through, where something placed ON the surface goes.
     *                 Not guaranteed to be air: it can hold a non-collidable block such as tall
     *                 grass, a snow layer or water, which the clip ignores; callers check
     *                 replaceability themselves.
     * @param location the exact hit point on the face
     */
    public record SurfacePick(BlockPos surface, Direction face, BlockPos adjacent, Vec3 location) {}

    /**
     * Spec 5.2's {@code surfacePick}: where on a surface the player is aiming, for placing
     * things there (Flame Shield walls, the Sun Warrior ring). Null when the ray hits no block
     * within {@code range}. Uses the hit face, never {@code BlockPos.containing}, so it works
     * for walls and ceilings in every axis direction (Amendment 2).
     */
    @Nullable
    public static SurfacePick surfacePick(Player player, double range) {
        BlockHitResult hit = raycastBlock(player, range);
        if (hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos surface = hit.getBlockPos().immutable();
        Direction face = hit.getDirection();
        return new SurfacePick(surface, face, surface.relative(face), hit.getLocation());
    }

    /**
     * Slack length used by {@link #tether(Entity, Entity, double, double)}: within 1.5 blocks
     * (arm's reach) a tethered target is not pulled any closer.
     */
    public static final double DEFAULT_TETHER_SLACK = 1.5;

    /**
     * Spec 5.2's {@code tether}, with the default slack of {@link #DEFAULT_TETHER_SLACK}. See
     * {@link #tether(Entity, Entity, double, double, double)}.
     */
    public static Vec3 tether(Entity anchor, Entity target, double maxLength, double strength) {
        return tether(anchor, target, DEFAULT_TETHER_SLACK, maxLength, strength);
    }

    /**
     * The velocity to add to {@code target} to pull it toward {@code anchor} (Fire Whip's
     * grab-and-pull), measured between the two entities' feet positions. {@link Vec3#ZERO}
     * when within {@code slack} (no pull) or beyond {@code maxLength} (the tether has snapped;
     * callers release); in between, the pull ramps linearly from 0 at the slack length to
     * {@code strength} blocks/tick at {@code maxLength}. The math is
     * {@link TargetingMath#tetherPull}. This only computes the velocity; the caller applies it
     * server side with {@code target.setDeltaMovement(target.getDeltaMovement().add(v))} and
     * sets {@code target.hurtMarked = true} so a player target receives it.
     */
    public static Vec3 tether(Entity anchor, Entity target, double slack, double maxLength,
                              double strength) {
        TargetingMath.Vec v = TargetingMath.tetherPull(vec(anchor.position()),
                vec(target.position()), slack, maxLength, strength);
        return v.equals(TargetingMath.Vec.ZERO) ? Vec3.ZERO : new Vec3(v.x(), v.y(), v.z());
    }

    private static boolean hasLineOfSight(Level level, Entity viewer, Vec3 from, Vec3 to) {
        BlockHitResult clip = level.clip(new ClipContext(
                from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
        return clip.getType() == HitResult.Type.MISS;
    }

    private static double distanceSqToBox(TargetingMath.Vec p, Entity e) {
        AABB b = e.getBoundingBox();
        return TargetingMath.distanceSqToBox(p, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ);
    }

    private static TargetingMath.Vec vec(Vec3 v) {
        return new TargetingMath.Vec(v.x, v.y, v.z);
    }
}
