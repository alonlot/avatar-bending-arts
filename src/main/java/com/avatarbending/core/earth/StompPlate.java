package com.avatarbending.core.earth;

/**
 * Pure timing and geometry of the Earthquake Stomp tap on a target: a dust line runs along the floor from
 * the heel at two ticks a block, and when it arrives a floor plate under the target tips up into a ramp.
 */
public final class StompPlate {
    private StompPlate() {}

    /** The dust line advances one block every this many ticks (the fissure walk's pace). */
    public static final int TICKS_PER_BLOCK = 2;
    /** The line never runs longer than this (1 s); farther targets get a faster line. */
    public static final int MAX_TRAVEL_TICKS = 20;
    /** The ramp tips this far off flat. */
    public static final double PITCH_DEG = 30.0;
    /** Ticks the plate takes to tip up to the full pitch. */
    public static final int TIP_TICKS = 4;
    /** Ticks the tipped plate stays before it settles back. */
    public static final int HOLD_TICKS = 12;
    /** Plate edge (blocks): a 3x3 plate. */
    public static final double SIZE = 3.0;
    public static final double THICKNESS = 0.5;
    /** Sideways skid speed given to the target (blocks per tick) and the share kept along the heading. */
    public static final double SIDE_PUSH = 0.32;
    public static final double BACK_PUSH = 0.12;

    /** Ticks the dust line runs over {@code distance} blocks (at least 1). */
    public static int travelTicks(double distance) {
        int n = (int) Math.ceil(Math.max(0.0, distance) * TICKS_PER_BLOCK);
        return Math.max(1, Math.min(MAX_TRAVEL_TICKS, n));
    }

    /** Pitch after {@code tick} ticks of tipping (eased out), 0 to {@link #PITCH_DEG}. */
    public static double pitchAt(int tick) {
        double f = Math.min(1.0, Math.max(0.0, tick / (double) TIP_TICKS));
        double e = 1.0 - (1.0 - f) * (1.0 - f);
        return PITCH_DEG * e;
    }

    /** Height of the plate's centre above the floor top for a plate pitched {@code pitchDeg} about its centre. */
    public static double centreHeight(double pitchDeg) {
        double p = Math.toRadians(pitchDeg);
        return SIZE / 2.0 * Math.sin(p) + THICKNESS / 2.0 * Math.cos(p);
    }

    /** Height of the high edge above the floor top at {@code pitchDeg}. */
    public static double highEdge(double pitchDeg) {
        return centreHeight(pitchDeg) + SIZE / 2.0 * Math.sin(Math.toRadians(pitchDeg));
    }

    /**
     * The skid given to a target on the ramp: sideways ({@code side} = +1 or -1 about the heading
     * (hx, hz)), a little back down the ramp toward the caster, so it slides off, not only up.
     * Returns (x, z).
     */
    public static double[] skid(double hx, double hz, int side) {
        double sx = -hz * side, sz = hx * side;
        return new double[] {sx * SIDE_PUSH - hx * BACK_PUSH, sz * SIDE_PUSH - hz * BACK_PUSH};
    }
}
