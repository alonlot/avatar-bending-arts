package com.avatarbending.entity.creatures;

/**
 * How a polar bear dog keeps itself and its rider afloat: pure rules (no Minecraft types) so they can be
 * unit tested. The bear rides with the waterline about at its belly (fluid height {@link #FLOAT_DEPTH}), so the
 * rider sits dry above it.
 */
public final class SwimLift {
    /** Depth of water over the bear's feet (blocks) at which it floats. */
    public static final double FLOAT_DEPTH = 0.95;
    /** Share of vertical speed kept each tick in the water (damps bobbing). */
    public static final double DAMPING = 0.8;

    private SwimLift() {}

    /** Upward push this tick for water {@code fluidHeight} blocks deep over the feet: none at or above the float depth. */
    public static double lift(double fluidHeight) {
        if (fluidHeight <= FLOAT_DEPTH) return 0.0;
        return Math.min(0.08, 0.03 + (fluidHeight - FLOAT_DEPTH) * 0.12);
    }

    /** The new vertical speed in the water: damped, plus the lift. */
    public static double verticalSpeed(double vy, double fluidHeight) {
        return vy * DAMPING + lift(fluidHeight);
    }

    // ------------------------------------------------------------------ eel hound

    /**
     * Depth of water over a ridden eel hound's feet (blocks) at which it floats: the waterline stays below the
     * rider's seat (the saddle is 0.9 above the feet), so the rider rides dry.
     */
    public static final double EEL_FLOAT_DEPTH = 0.6;
    /** Strongest upward speed the float rule adds in one tick. */
    public static final double EEL_MAX_LIFT = 0.1;

    /**
     * Upward push this tick for a ridden eel hound with {@code fluidHeight} blocks of water over its feet: none
     * while the rider holds descend (it dives as asked) and none at or above the surface float depth.
     */
    public static double eelLift(double fluidHeight, boolean descend) {
        if (descend || fluidHeight <= EEL_FLOAT_DEPTH) return 0.0;
        return Math.min(EEL_MAX_LIFT, 0.01 + (fluidHeight - EEL_FLOAT_DEPTH) * 0.12);
    }

    /**
     * The ridden eel hound's new vertical speed: untouched while diving or at the float depth, else eased
     * toward the lift speed (a hound that splashed down at -0.7 is turned around over a few ticks, not at once).
     */
    public static double eelVerticalSpeed(double vy, double fluidHeight, boolean descend) {
        if (descend || fluidHeight <= EEL_FLOAT_DEPTH) return vy;
        return vy + (eelLift(fluidHeight, false) - vy) * 0.35;
    }
}
