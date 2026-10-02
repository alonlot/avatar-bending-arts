package com.avatarbending.core.earth;

/**
 * Spring — "more earthbenders are born in spring, and all earthbenders gain power during it".
 * Phase ruling P-10: no seasons mod; spring is the first {@code springDays} of every
 * {@code yearDays} in-game days, counted from world day time.
 */
public final class SpringCalendar {
    public static final long TICKS_PER_DAY = 24000L;

    private SpringCalendar() {}

    public static boolean isSpring(long dayTime, int springDays, int yearDays) {
        if (yearDays <= 0 || springDays <= 0) return false;
        long day = Math.floorDiv(dayTime, TICKS_PER_DAY);
        return Math.floorMod(day, (long) yearDays) < Math.min(springDays, yearDays);
    }
}
