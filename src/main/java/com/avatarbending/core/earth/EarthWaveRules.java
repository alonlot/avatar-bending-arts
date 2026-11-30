package com.avatarbending.core.earth;

/**
 * Pure rules of Earth Wave (earth spec #8): how long and how fast the ridden wave runs, how it
 * meets the terrain ahead, how far the outward surge travels, and which face the earth elevator
 * climbs. No Minecraft types: unit-tested, and the construct and abilities only read them.
 */
public final class EarthWaveRules {
    /** Ride length of a tap and of a full hold (ticks, before the Jing release). */
    public static final int TAP_RIDE_TICKS = 60;
    public static final int FULL_RIDE_TICKS = 160;
    public static final int MAX_RIDE_TICKS = 320;
    /** Blocks per tick the wave starts at and reaches (a tap) / reaches at a full hold. */
    public static final double START_SPEED = 0.18;
    public static final double TAP_TOP_SPEED = 0.38;
    public static final double FULL_TOP_SPEED = 0.48;
    /** Ticks to get from the start speed to the top speed. */
    public static final int RAMP_TICKS = 12;
    /** Crest scale: the height the rider stands above the ground is {@link #CREST_HEIGHT} x scale. */
    public static final double CREST_HEIGHT = 0.8;
    /** Highest step the wave rolls up, and deepest drop it follows down, in blocks. */
    public static final int MAX_STEP_UP = 1;
    public static final int MAX_STEP_DOWN = 3;
    /** Consecutive non-earth ground blocks the wave coasts over before it starves and falls apart. */
    public static final int MAX_STARVED = 3;
    /** Outward surge length (blocks): 8 at a plain release, at least 5, at most 14. */
    public static final int SURGE_BASE = 8;
    public static final int SURGE_MIN = 5;
    public static final int SURGE_MAX = 14;
    /** The earth elevator climbs faces from 2 up to this many blocks tall. */
    public static final int ELEVATOR_MIN_FACE = 2;
    public static final int ELEVATOR_MAX_FACE = 12;

    /** What the wave does on reaching the next column. */
    public enum Step { LEVEL, UP, DOWN, BLOCKED, CLIFF }

    private EarthWaveRules() {}

    /** Ride ticks: 60 tapped, 160 at a full hold, times the release, at most 320. */
    public static int rideTicks(float charge, float release) {
        float c = clamp01(charge);
        int base = Math.round(TAP_RIDE_TICKS + (FULL_RIDE_TICKS - TAP_RIDE_TICKS) * c);
        return Math.max(1, Math.min(MAX_RIDE_TICKS, Math.round(base * EarthRules.clampRelease(release))));
    }

    /** Top speed (blocks per tick): faster for a longer hold. */
    public static double topSpeed(float charge) {
        return TAP_TOP_SPEED + (FULL_TOP_SPEED - TAP_TOP_SPEED) * clamp01(charge);
    }

    /** Speed after {@code ridden} ticks: an eased ramp from {@link #START_SPEED} to {@code top}. */
    public static double speedAt(int ridden, double top) {
        if (ridden <= 0) return START_SPEED;
        if (ridden >= RAMP_TICKS) return top;
        double x = ridden / (double) RAMP_TICKS;
        double eased = 1 - (1 - x) * (1 - x);
        return START_SPEED + (top - START_SPEED) * eased;
    }

    /** Crest scale: 1 tapped, 1.45 at a full hold. */
    public static float crestScale(float charge) {
        return 1f + 0.45f * clamp01(charge);
    }

    /**
     * The grinding loop's pitch "pitched to the player's speed" (earth spec 8): 0.7 standing,
     * 1.3 at {@link #FULL_TOP_SPEED}, clamped to [0.6, 1.4].
     */
    public static float loopPitch(double speed) {
        float p = (float) (0.7 + 0.6 * (speed / FULL_TOP_SPEED));
        return Math.max(0.6f, Math.min(1.4f, p));
    }

    /**
     * How the wave meets the next column, given {@code rise} = the next ground's top minus the
     * current ground's top in whole blocks, or {@code null} when no ground was found within
     * {@link #MAX_STEP_DOWN} below. {@code clear} is whether the rider has head room there.
     */
    public static Step step(Integer rise, boolean clear) {
        if (rise == null) return Step.CLIFF;
        if (rise > MAX_STEP_UP || !clear) return Step.BLOCKED;
        if (rise < -MAX_STEP_DOWN) return Step.CLIFF;
        if (rise > 0) return Step.UP;
        if (rise < 0) return Step.DOWN;
        return Step.LEVEL;
    }

    /** Outward surge length for a release: 8 at a plain release, 5..14. */
    public static int surgeLength(float release) {
        return Math.max(SURGE_MIN, Math.min(SURGE_MAX, Math.round(SURGE_BASE * EarthRules.clampRelease(release))));
    }

    /**
     * Which face the earth elevator climbs: {@code heights[i]} is the face height (solid blocks
     * stacked from the feet up, with standing room on top; 0 when none) in direction {@code i};
     * {@code looked} is the index the bender faces. The looked-at face wins when it is climbable,
     * otherwise the tallest climbable one (lowest index on a tie). Returns -1 when none is.
     */
    public static int elevatorFace(int[] heights, int looked) {
        if (looked >= 0 && looked < heights.length && climbable(heights[looked])) return looked;
        int best = -1;
        for (int i = 0; i < heights.length; i++) {
            if (climbable(heights[i]) && (best < 0 || heights[i] > heights[best])) best = i;
        }
        return best;
    }

    public static boolean climbable(int height) {
        return height >= ELEVATOR_MIN_FACE && height <= ELEVATOR_MAX_FACE;
    }

    /** Elevator speed (blocks per tick) at {@code risen} of {@code total} blocks: eased in and out. */
    public static double elevatorSpeed(double risen, int total) {
        if (total <= 0) return 0;
        double x = Math.max(0, Math.min(1, risen / total));
        return 0.12 + 0.26 * Math.sin(Math.PI * Math.min(1.0, x + 0.08));
    }

    static float clamp01(float v) {
        if (!Float.isFinite(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
