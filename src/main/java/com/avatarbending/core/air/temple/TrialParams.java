package com.avatarbending.core.air.temple;

/**
 * Per-(kind, level) numbers. Deviation (labelled, master spec 4): canon names the trial kinds
 * and says they escalate ("gates at increasing speeds, pole-field timings, airball scores,
 * obstacle-course times ... meditation durations") but gives no numbers; these are the mod's.
 *
 * limitTicks: time allowed. required: checkpoints / goals / fires / laps, or for MEDITATION the
 * stillness ticks needed. speed: gate panel angular speed in radians per tick (GATES only).
 */
public record TrialParams(long limitTicks, int required, float speed) {
    // rows follow TrialKind's declaration order
    private static final long[][] LIMIT = {
            {600, 500, 420, 360},        // GATES
            {900, 800, 700, 600},        // POLE_FIELD
            {1400, 1150, 950, 800},      // OBSTACLE_COURSE
            {2400, 2400, 2000, 1600},    // AIRBALL
            {1200, 1600, 2000, 2400},    // STRAW_BUNDLE
            {1220, 2420, 3620, 6020},    // MEDITATION (1, 2, 3, 5 minutes + grace)
            {1200, 1500, 1800, 2100},    // BAGUA_CIRCLE
            {600, 560, 520, 480},        // WIND_HALLWAY_GLIDE
            {900, 780, 680, 600},        // RACETRACK
    };
    private static final int[][] REQUIRED = {
            {0, 0, 0, 0},
            {6, 9, 12, 16},
            {0, 0, 0, 0},
            {1, 2, 3, 5},
            {1, 2, 3, 4},
            {1200, 2400, 3600, 6000},
            {3, 5, 8, 12},
            {4, 6, 8, 10},
            {3, 3, 3, 3},
    };
    private static final float[] GATE_SPEED = {0.08f, 0.11f, 0.15f, 0.20f};

    public static TrialParams of(TrialKind kind, int level) {
        if (kind == null || level < 0 || level >= TierLadder.LEVELS) {
            throw new IllegalArgumentException("no tier for " + kind + " level " + level);
        }
        int row = kind.ordinal();
        float speed = kind == TrialKind.GATES ? GATE_SPEED[level] : 0f;
        return new TrialParams(LIMIT[row][level], REQUIRED[row][level], speed);
    }
}
