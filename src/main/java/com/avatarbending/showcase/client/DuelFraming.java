package com.avatarbending.showcase.client;

/** Numbers of the duel tracking camera (dev tooling, pure): how far back to stand and how fast to move. */
public final class DuelFraming {
    /** Camera distance per block between the two fighters. */
    public static final double DOLLY_PER_BLOCK = 0.62;
    public static final double DOLLY_MARGIN = 2.5;
    /** The camera never moves faster than this, in blocks per game tick. */
    public static final double MAX_STEP_PER_TICK = 0.25;

    private DuelFraming() {}

    /** Distance from the fighters' line: the scene's own close framing, or further back when they are far apart. */
    public static double distance(double baseDistance, double separation) {
        return Math.max(baseDistance, DOLLY_PER_BLOCK * Math.abs(separation) + DOLLY_MARGIN);
    }

    /** Moves {@code current} toward {@code target} by at most {@code MAX_STEP_PER_TICK * ticks}. */
    public static double approach(double current, double target, double ticks) {
        double max = MAX_STEP_PER_TICK * Math.max(0.0, ticks);
        double d = target - current;
        return Math.abs(d) <= max ? target : current + Math.signum(d) * max;
    }
}
