package com.avatarbending.ability.fire;

/**
 * The numbers and pure maths of Flame Charge (canon "flame charge / fire dash; recoiling jet", Fire
 * spec ability 10, Adept) and its recoil variant. No Minecraft types, so
 * {@code FlameChargeMathTest} can pin them down.
 *
 * <p><b>The dash.</b> A bounded rocket along the caster's aim: an impulse of {@link #DASH_SPEED}
 * blocks/tick, with the vertical part clamped ({@link #MIN_DASH_Y}..{@link #MAX_DASH_Y}, so a dash
 * is a horizontal rush with at most a hop, never a launch into the sky or a dive) and the whole
 * thing clamped to {@link #MAX_SPEED}. It lasts {@link #DASH_TICKS} ticks, its horizontal speed
 * decaying to {@link #END_SPEED_FRACTION} of the start ({@link #horizontalScale}), for about
 * 8 blocks on level ground (the plan's dash distance).
 */
public final class FlameChargeMath {
    private FlameChargeMath() {}

    /** Impulse blocks/tick at the start of the dash. */
    public static final double DASH_SPEED = 1.5;
    /** Hard cap on any velocity this ability sets (the dash and the recoil). */
    public static final double MAX_SPEED = 1.8;
    /** Vertical velocity limits of a dash impulse: a hop at most, never a dive into the floor. */
    public static final double MAX_DASH_Y = 0.45;
    public static final double MIN_DASH_Y = -0.35;
    /** Ticks the dash construct lives (the dash window). */
    public static final int DASH_TICKS = 8;
    /** Horizontal speed at the last tick of the dash, as a fraction of the start. */
    public static final double END_SPEED_FRACTION = 0.4;

    /** Base damage of the charge (before FireDamage.scale); each creature is hit at most once. */
    public static final float IMPACT_DAMAGE = 6.0f;
    public static final int IGNITE_SECONDS = 1;
    /** Creatures touching the caster's box grown by this much (blocks) along the path are hit. */
    public static final double PATH_INFLATE = 0.6;
    /** At the end of the dash, creatures within this radius of the caster are hit (impact burst). */
    public static final double IMPACT_RADIUS = 1.8;
    /** Fires the trail may start per cast: bounds the world edit. */
    public static final int TRAIL_BLOCK_CAP = 6;
    /** A fire is tried under the caster every this many ticks while they are on the ground. */
    public static final int TRAIL_EVERY_TICKS = 2;
    /** Speed fraction kept by the caster at an impact (they stop short, they do not tunnel on). */
    public static final double BRAKE_FRACTION = 0.15;
    /** How far past the dash step the wall probe reaches, so a fast dash cannot skip a wall. */
    public static final double WALL_PROBE_EXTRA = 0.5;
    public static final double MIN_WALL_PROBE = 0.8;
    /** Push on a creature that was hit: along the dash, and a little lift (before its knockback resistance). */
    public static final double TARGET_PUSH = 0.6;
    public static final double TARGET_LIFT = 0.25;

    /** Recoil variant ("recoiling jet"): the speed backward and the lift. */
    public static final double RECOIL_SPEED = 1.3;
    public static final double RECOIL_LIFT = 0.35;

    /**
     * The dash impulse {@code {x, y, z}} for a look vector (not necessarily normalised; a
     * non-finite or zero look gives a standing hop of 0). The vertical part follows the aim but is
     * clamped; the horizontal part is whatever keeps the total at {@link #DASH_SPEED}; the whole is
     * clamped to {@link #MAX_SPEED}. Looking straight up or down gives no horizontal part.
     */
    public static double[] dashVelocity(double lookX, double lookY, double lookZ) {
        double len = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        if (!Double.isFinite(len) || len < 1e-6) return new double[] {0.0, 0.0, 0.0};
        double y = MovementRules.clamp(lookY / len * DASH_SPEED, MIN_DASH_Y, MAX_DASH_Y);
        double h = Math.sqrt(Math.max(0.0, DASH_SPEED * DASH_SPEED - y * y));
        double[] dir = MovementRules.horizontalDir(lookX, lookZ);
        return MovementRules.clampMagnitude(dir[0] * h, y, dir[1] * h, MAX_SPEED);
    }

    /**
     * The recoil impulse {@code {x, y, z}}: {@link #RECOIL_SPEED} horizontally AWAY from the look
     * direction (its horizontal part, so looking up or down does not change which way you are
     * thrown) and {@link #RECOIL_LIFT} up. Looking straight up or down has no horizontal part, so
     * it is just the lift. Clamped to {@link #MAX_SPEED}.
     */
    public static double[] recoilVelocity(double lookX, double lookY, double lookZ) {
        double[] dir = MovementRules.horizontalDir(lookX, lookZ);
        return MovementRules.clampMagnitude(-dir[0] * RECOIL_SPEED, RECOIL_LIFT, -dir[1] * RECOIL_SPEED, MAX_SPEED);
    }

    /**
     * Multiplier on the dash's initial horizontal speed at {@code tick} (0 = the cast tick):
     * 1 at tick 0, falling linearly to {@link #END_SPEED_FRACTION} at {@link #DASH_TICKS} and held
     * there beyond it; a negative tick counts as 0.
     */
    public static double horizontalScale(int tick) {
        double f = Math.max(0, Math.min(DASH_TICKS, tick)) / (double) DASH_TICKS;
        return 1.0 - (1.0 - END_SPEED_FRACTION) * f;
    }

    /**
     * How far ahead (from the caster's centre) the wall probe looks for a dash currently moving
     * {@code speed} blocks/tick: this tick's step plus {@link #WALL_PROBE_EXTRA} (the caster is
     * 0.3 wide), at least {@link #MIN_WALL_PROBE}. A wall farther than the next step is not an
     * impact yet.
     */
    public static double wallProbeLength(double speed) {
        return Math.max(MIN_WALL_PROBE, (Double.isFinite(speed) ? Math.abs(speed) : 0.0) + WALL_PROBE_EXTRA);
    }

    /**
     * The block column {@code {x, z}} a trail fire goes in: the first cell BEHIND the caster (against the
     * dash direction {@code dirX, dirZ}) whose footprint does not overlap the caster's own box (centred
     * {@code (x, z)}, half width {@code halfWidth}). A fire in a cell the caster overlaps ignites the
     * caster (vanilla fire sets whatever stands in it alight), so the dash lights the ground it has just
     * left, not the ground it is standing in. Null when there is no direction (nothing is behind).
     */
    public static int[] trailCell(double x, double z, double dirX, double dirZ, double halfWidth) {
        double[] d = MovementRules.horizontalDir(dirX, dirZ);
        if (d[0] == 0.0 && d[1] == 0.0) return null;
        double hw = Math.max(0.0, Double.isFinite(halfWidth) ? halfWidth : 0.0);
        for (int i = 0; i <= 16; i++) {
            double back = hw + 0.05 + 0.25 * i;
            int cx = (int) Math.floor(x - d[0] * back);
            int cz = (int) Math.floor(z - d[1] * back);
            boolean overlapsX = cx < x + hw && cx + 1 > x - hw;
            boolean overlapsZ = cz < z + hw && cz + 1 > z - hw;
            if (!(overlapsX && overlapsZ)) return new int[] {cx, cz};
        }
        return null;
    }

    /** Whether the tick-{@code tick} trail fire is due. */
    public static boolean trailDue(int tick) {
        return tick > 0 && tick % TRAIL_EVERY_TICKS == 0;
    }

    /**
     * The push {@code {x, y, z}} a creature that was hit takes, along the dash direction
     * ({@code dirX, dirZ}, a unit vector), reduced by its knockback resistance (0..1).
     */
    public static double[] targetPush(double dirX, double dirZ, double knockbackResistance) {
        double k = 1.0 - MovementRules.clamp(knockbackResistance, 0.0, 1.0);
        return new double[] {dirX * TARGET_PUSH * k, TARGET_LIFT * k, dirZ * TARGET_PUSH * k};
    }
}
