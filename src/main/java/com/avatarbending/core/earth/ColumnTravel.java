package com.avatarbending.core.earth;

/**
 * Pure timing and geometry of the Rock Column tap on a target: the heel stamp, the mound that runs
 * along the floor to the target, and the leaning column that pops up under its feet.
 */
public final class ColumnTravel {
    private ColumnTravel() {}

    /** Ticks from the cast to the heel slamming down (the release clip's stamp beat). */
    public static final int STAMP_TICKS = 6;
    /** Blocks the mound advances per tick (about 15 blocks a second). */
    public static final double MOUND_STEP = 0.75;
    /** The longest the mound is seen running; farther targets get a faster mound. */
    public static final int MAX_TRAVEL_TICKS = 7;
    /** The cast-to-erupt delay never exceeds this (0.8 s). */
    public static final int MAX_ERUPT_TICKS = 16;
    /** The column leans this far off vertical, away from the caster. */
    public static final double LEAN_DEG = 22.0;
    /** Horizontal launch speed added along the lean. */
    public static final double LAUNCH_ALONG = 0.6;
    /** A column that hits a target is at least this tall. */
    public static final int MIN_TARGET_HEIGHT = 4;

    /** Ticks the mound runs for a target {@code distance} blocks away (at least 1). */
    public static int travelTicks(double distance) {
        int n = (int) Math.ceil(Math.max(0.0, distance) / MOUND_STEP);
        return Math.max(1, Math.min(MAX_TRAVEL_TICKS, n));
    }

    /** Ticks from the cast to the real raise: stamp, mound run, then the rise. */
    public static int eruptTicks(double distance, int riseTicks) {
        return Math.min(MAX_ERUPT_TICKS, STAMP_TICKS + travelTicks(distance) + riseTicks);
    }

    /** Height of a column that meets a target. */
    public static int targetHeight(int height) {
        return Math.max(MIN_TARGET_HEIGHT, height);
    }

    /** Unit horizontal heading (x, z) from the caster to the target, or null when they overlap. */
    public static double[] heading(double dx, double dz) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0E-4) return null;
        return new double[] {dx / len, dz / len};
    }

    /** Unit axis (x, y, z) of a column leaning {@code leanDeg} off vertical toward the heading. */
    public static double[] axis(double[] heading, double leanDeg) {
        double l = Math.toRadians(leanDeg);
        return new double[] {heading[0] * Math.sin(l), Math.cos(l), heading[1] * Math.sin(l)};
    }
}
