package com.avatarbending.primitive;

/**
 * Pure maths for travelling constructs (a fireball, a missile, later water/earth/air projectiles):
 * swept collision and lifetime. No Minecraft types, so it is JUnit-testable without a game; the
 * Minecraft-aware adapter is {@code entity.fire.FireProjectileConstruct}.
 *
 * <p><b>Why a swept test:</b> a fast projectile moves several blocks per tick. Testing only its
 * position at the end of each step (or relying on {@code Entity.move}, which stops at walls but
 * reports no entity hit) lets it jump clean over a thin target that lies between two steps -
 * "tunnelling". Instead each step is the segment {@code from -> to} and the target's (inflated)
 * box is intersected with that whole segment.
 */
public final class ProjectileMath {

    /** Returned by {@link #segmentBoxEntry} when the segment never touches the box. */
    public static final double MISS = -1.0;

    /** Hard cap on a projectile's life: 20 seconds. Nothing in the catalogue flies longer. */
    public static final int MAX_LIFE_TICKS = 400;

    private ProjectileMath() {}

    /**
     * The fraction {@code t} in [0, 1] along the segment {@code (fx,fy,fz) -> (tx,ty,tz)} at which
     * it first touches the axis-aligned box, or {@link #MISS}. A segment that STARTS inside the box
     * hits at {@code 0}. Slab method. Non-finite input, or a box with min &gt; max on any axis,
     * matches nothing.
     */
    public static double segmentBoxEntry(double fx, double fy, double fz,
                                         double tx, double ty, double tz,
                                         double minX, double minY, double minZ,
                                         double maxX, double maxY, double maxZ) {
        if (!allFinite(fx, fy, fz, tx, ty, tz, minX, minY, minZ, maxX, maxY, maxZ)) return MISS;
        if (minX > maxX || minY > maxY || minZ > maxZ) return MISS;

        double tMin = 0.0;
        double tMax = 1.0;
        double[] from = {fx, fy, fz};
        double[] delta = {tx - fx, ty - fy, tz - fz};
        double[] lo = {minX, minY, minZ};
        double[] hi = {maxX, maxY, maxZ};
        for (int axis = 0; axis < 3; axis++) {
            if (Math.abs(delta[axis]) < 1e-12) {
                // Parallel to this slab: it can only hit if the start already lies inside it.
                if (from[axis] < lo[axis] || from[axis] > hi[axis]) return MISS;
                continue;
            }
            double t1 = (lo[axis] - from[axis]) / delta[axis];
            double t2 = (hi[axis] - from[axis]) / delta[axis];
            if (t1 > t2) {
                double swap = t1;
                t1 = t2;
                t2 = swap;
            }
            tMin = Math.max(tMin, t1);
            tMax = Math.min(tMax, t2);
            if (tMin > tMax) return MISS;
        }
        return tMin;
    }

    /**
     * Which of two hits on the same step is reached first. {@code entityT} and {@code blockT} are
     * the fractions along the step ({@link #MISS} for no hit). True when the ENTITY is the one to
     * resolve: it exists and the block either does not or is no nearer. A tie goes to the entity.
     */
    public static boolean entityIsNearer(double entityT, double blockT) {
        if (entityT < 0) return false;
        return blockT < 0 || entityT <= blockT;
    }

    /** The step fraction of a block hit that is {@code distanceToHit} along a step of
     *  {@code segmentLength}, clamped to [0, 1]. A zero-length step hits at its start. */
    public static double blockHitFraction(double distanceToHit, double segmentLength) {
        if (!(segmentLength > 1e-12)) return 0.0;
        return Math.max(0.0, Math.min(1.0, distanceToHit / segmentLength));
    }

    /**
     * Ticks a projectile of the given {@code speed} (blocks per tick) needs to fly {@code range}
     * blocks, rounded up, plus {@code margin} spare ticks, capped at {@link #MAX_LIFE_TICKS}.
     *
     * @throws IllegalArgumentException for a non-positive or non-finite speed or range.
     */
    public static int lifeTicksFor(double range, double speed, int margin) {
        if (!(speed > 0.0) || !Double.isFinite(speed)) {
            throw new IllegalArgumentException("speed must be positive and finite: " + speed);
        }
        if (!(range > 0.0) || !Double.isFinite(range)) {
            throw new IllegalArgumentException("range must be positive and finite: " + range);
        }
        double flight = Math.ceil(range / speed);
        double life = flight + Math.max(0, margin);
        return (int) Math.min(MAX_LIFE_TICKS, life);
    }

    /** A flight with less than this left to fly (blocks) is spent: absorbs the float error that
     *  repeated subtraction of step lengths leaves behind. */
    public static final double SPENT_EPSILON = 1e-6;

    /**
     * How much of a step may be flown when only {@code remaining} blocks of range are left: 1 for
     * a step that fits, otherwise the fraction that lands exactly on the range limit. Together
     * with {@link #isSpent} this makes a projectile's total travel EXACTLY its range instead of
     * up to one whole step more (a tap used to out-range a charged shot by several blocks).
     * A zero-length step scales by 1 (nothing to clamp); a non-positive remainder gives 0.
     */
    public static double stepScale(double remaining, double stepLength) {
        if (!(stepLength > 1e-12)) return 1.0;
        if (!(remaining > 0.0)) return 0.0;
        return Math.min(1.0, remaining / stepLength);
    }

    /** True once the range is used up (to within {@link #SPENT_EPSILON}); NaN counts as spent. */
    public static boolean isSpent(double remaining) {
        return !(remaining > SPENT_EPSILON);
    }

    private static boolean allFinite(double... values) {
        for (double v : values) {
            if (!Double.isFinite(v)) return false;
        }
        return true;
    }
}
