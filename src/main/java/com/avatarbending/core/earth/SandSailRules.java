package com.avatarbending.core.earth;

/**
 * Pure rules of sand sailing (Sand Spout's shift variant; the Si Wong sandbenders driving their
 * sand-sailers with a plume thrown behind): the speed ramp, the on-sand gate, the coast off sand
 * and the steering. No Minecraft types, so every rule is unit-tested.
 */
public final class SandSailRules {
    /** Cruising speed: 8 blocks a second. */
    public static final double CRUISE = 0.4;
    /** Ticks to reach cruising speed from rest (0.5 s). */
    public static final int RAMP_TICKS = 10;
    /** Ticks the bender coasts after leaving sand before the sail ends. */
    public static final int COAST_TICKS = 8;
    /** Most the heading may turn toward the look in one tick (radians): about 9 degrees. */
    public static final double MAX_TURN = Math.toRadians(9.0);
    /** Ticks after the cast during which the sneak that selected the variant does not end the sail. */
    public static final int SNEAK_GRACE = 12;
    /** Chi drawn per tick of sailing (a second costs one point; the cast itself costs the rest). */
    public static final float CHI_PER_TICK = 0.05f;
    public static final int BASE_DURATION = 240;
    public static final int MAX_DURATION = 480;

    private SandSailRules() {}

    /** Speed after {@code ticksOn} ticks of sailing: a smooth ease from 0 up to {@link #CRUISE}. */
    public static double rampSpeed(int ticksOn) {
        if (ticksOn <= 0) return 0.0;
        if (ticksOn >= RAMP_TICKS) return CRUISE;
        double t = ticksOn / (double) RAMP_TICKS;
        return CRUISE * t * (2.0 - t);
    }

    /**
     * The speed this tick. On sand: the ramp. Off sand: the speed at the moment sand was left, halving
     * its way to a stop over {@link #COAST_TICKS} ({@code offSandTicks} counts from 1).
     */
    public static double speed(int ticksOn, boolean onSand, int offSandTicks) {
        if (onSand) return rampSpeed(ticksOn);
        if (offSandTicks > COAST_TICKS) return 0.0;
        double base = rampSpeed(ticksOn);
        return base * (1.0 - (offSandTicks - 1) / (double) COAST_TICKS) * 0.75;
    }

    /** True while the sail should go on: sand underfoot, or still inside the coast. */
    public static boolean sailing(boolean onSand, int offSandTicks) {
        return onSand || offSandTicks <= COAST_TICKS;
    }

    /**
     * Steering: the new heading (x, z, unit) after turning {@code heading} toward {@code look} by at
     * most {@link #MAX_TURN}. A zero look keeps the heading.
     */
    public static double[] steer(double hx, double hz, double lx, double lz) {
        double ll = Math.hypot(lx, lz);
        double hl = Math.hypot(hx, hz);
        if (ll < 1.0E-6) return hl < 1.0E-6 ? new double[]{0, 1} : new double[]{hx / hl, hz / hl};
        lx /= ll;
        lz /= ll;
        if (hl < 1.0E-6) return new double[]{lx, lz};
        hx /= hl;
        hz /= hl;
        double a = Math.atan2(hx * lz - hz * lx, hx * lx + hz * lz); // signed angle heading -> look
        double turn = Math.max(-MAX_TURN, Math.min(MAX_TURN, a));
        double c = Math.cos(turn);
        double s = Math.sin(turn);
        return new double[]{hx * c - hz * s, hx * s + hz * c};
    }

    /** The ticks a sail lasts: {@link #BASE_DURATION} scaled by the release, capped. */
    public static int duration(float release) {
        return EarthRules.scaledTicks(BASE_DURATION, release, MAX_DURATION);
    }
}
