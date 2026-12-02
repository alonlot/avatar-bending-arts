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
}
