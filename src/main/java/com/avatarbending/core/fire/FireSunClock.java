package com.avatarbending.core.fire;

/**
 * The pure sun-height / day-count maths FireChiSampler feeds with a level's day time. No
 * Minecraft types, so it is unit testable. A Minecraft day is {@value #TICKS_PER_DAY} ticks: day
 * time 0 is sunrise, 6000 solar noon, 12000 sunset, 18000 midnight.
 */
public final class FireSunClock {
    public static final long TICKS_PER_DAY = 24000L;

    private FireSunClock() {}

    /** -1 at midnight, 0 at sunrise and sunset, +1 at solar noon. Safe for any (even negative) day time. */
    public static float sunHeight(long dayTime) {
        double timeOfDay = Math.floorMod(dayTime, TICKS_PER_DAY) / (double) TICKS_PER_DAY;
        return (float) Math.cos((timeOfDay - 0.25) * (Math.PI * 2));
    }

    /** Whole in-game days elapsed (floor division, so negative day times do not alias day 0). */
    public static long dayCount(long dayTime) {
        return Math.floorDiv(dayTime, TICKS_PER_DAY);
    }
}
