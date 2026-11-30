package com.avatarbending.core.air;

/**
 * "Airbending was near-nonexistent for 170 years; nobody has experience fighting it" (Air spec
 * line 103). A mob's first encounter lasts a short window, then it has learned. Pure. CONSTANT.
 */
public final class UnusedToAir {
    public static final int FIRST_ENCOUNTER_WINDOW_TICKS = 200;
    public static final int MIS_TRACK_TICKS = 30;

    private UnusedToAir() {}

    /** @param firstSeenGameTime {@code < 0} when the mob has never met airbending. */
    public static boolean inFirstEncounter(long firstSeenGameTime, long now) {
        return firstSeenGameTime < 0 || now - firstSeenGameTime <= FIRST_ENCOUNTER_WINDOW_TICKS;
    }

    /** The confusion window is half-open: {@code [hit, until)}. */
    public static boolean stillMisTracking(long misTrackUntil, long now) {
        return now < misTrackUntil;
    }
}
