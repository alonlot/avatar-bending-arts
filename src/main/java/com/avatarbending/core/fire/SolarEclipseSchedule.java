package com.avatarbending.core.fire;

/**
 * Minecraft has no native solar eclipse event, so this mod defines one as a deterministic
 * day-count schedule - a declared deviation per master spec section 4 (the deviation is in the
 * calendar, not in what fire does). A solar eclipse lasts one full in-game day every
 * {@link #ECLIPSE_PERIOD_DAYS} days.
 *
 * <p>Ruling (Plan 1D tasks 3-5): the eclipse falls on day {@link #ECLIPSE_DAY_OFFSET} of each
 * period, NOT on day 0 as the plan text had it. Every new world starts at day 0, so a day-0
 * eclipse would have zeroed fire damage and chi regeneration for every new player's entire first
 * day (and for the whole day-0 of any freshly created GameTest or test world).
 */
public final class SolarEclipseSchedule {
    public static final long ECLIPSE_PERIOD_DAYS = 100L;
    /** First eclipse is on day 60; then 160, 260, ... Must be in [1, ECLIPSE_PERIOD_DAYS). */
    public static final long ECLIPSE_DAY_OFFSET = 60L;

    private SolarEclipseSchedule() {}

    public static boolean isEclipseDay(long dayCount) {
        return Math.floorMod(dayCount, ECLIPSE_PERIOD_DAYS) == ECLIPSE_DAY_OFFSET;
    }
}
