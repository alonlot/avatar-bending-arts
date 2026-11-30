package com.avatarbending.core.air;

/**
 * Bison whistle reach (Air spec line 387). Pure, so it is unit-testable without a game bootstrap;
 * {@code item.air.BisonWhistleItem} uses it. Numbers are CONSTANT.
 */
public final class WhistleRange {
    /** DEVIATION: canon calls from "long distance"; capped for server cost. */
    public static final double CALL_RANGE = 48.0;
    /**
     * Hard cap for an amplified call: Plan 4B's Breath of Wind blows the whistle beyond
     * CALL_RANGE, and the entity scan grows with the cube of the range.
     */
    public static final double MAX_CALL_RANGE = 128.0;

    private WhistleRange() {}

    /** Clamps a requested call range to [0, MAX_CALL_RANGE]; NaN and negatives reach nobody. */
    public static double clamp(double range) {
        if (!(range > 0)) return 0.0;
        return Math.min(range, MAX_CALL_RANGE);
    }
}
