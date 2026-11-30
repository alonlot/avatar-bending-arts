package com.avatarbending.core.water;

/**
 * The swamp skiff (water spec 5, ruling B-12): a flat-bottomed boat propelled by the rigid Foggy
 * Swamp propeller motion, faster than a vanilla boat for a bender. Pure.
 *
 * <p>Applied once per tick on top of vanilla boat physics (friction 0.9 on water), a
 * multiplier k settles at k/(1-0.9k) times the paddle acceleration instead of 1/(1-0.9):
 * k = 1.02 is about 24% faster at steady state.
 */
public final class SkiffRules {
    public static final double BOOST_PER_TICK = 1.02;
    public static final double MAX_SPEED = 0.55;

    private SkiffRules() {}

    /** Horizontal speed (blocks/tick) after this tick's bending thrust. */
    public static double boostedSpeed(double current, boolean waterbender, boolean onWater) {
        if (!waterbender || !onWater || current <= 0.0) return current;
        if (current >= MAX_SPEED) return current;
        return Math.min(MAX_SPEED, current * BOOST_PER_TICK);
    }
}
