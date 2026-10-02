package com.avatarbending.core.air;

/**
 * Ruling R-SEASON: no season system exists, so the season is derived from the world day count,
 * four seasons of eight days. Flagged for Phase 5 to replace with a shared season source. Pure.
 */
public final class AirSeason {
    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }

    public static final int DAYS_PER_SEASON = 8;
    public static final int DAYS_PER_YEAR = DAYS_PER_SEASON * 4;

    private AirSeason() {}

    public static Season of(long dayCount) {
        int dayOfYear = (int) Math.floorMod(dayCount, (long) DAYS_PER_YEAR);
        return Season.values()[dayOfYear / DAYS_PER_SEASON];
    }

    /** Air spec line 104: "airbenders increase in power during autumn". */
    public static boolean isAutumn(long dayCount) {
        return of(dayCount) == Season.AUTUMN;
    }
}
