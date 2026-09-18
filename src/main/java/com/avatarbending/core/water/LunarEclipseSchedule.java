package com.avatarbending.core.water;

/**
 * Deviation D8 (ruling P-4). Vanilla has no eclipse, so the mod defines one: every
 * {@link #PERIOD_FULL_MOONS}th full moon (the 8th, 16th, ... counting day 0 as the first), night
 * ticks {@link #WINDOW_START}-{@link #WINDOW_END} of that night. Water spec 2.1 "Lunar eclipse": the
 * moon's absence is a complete loss of waterbending. The window is shortened per spec open item 6.
 * The period is configurable (WaterConfig lunar.eclipse_period_full_moons); callers that know the
 * config pass it to the two-argument overload. Pure: no Minecraft types.
 */
public final class LunarEclipseSchedule {
    public static final int PERIOD_FULL_MOONS = 8;
    public static final long WINDOW_START = 16000L;
    public static final long WINDOW_END = 20000L;

    private LunarEclipseSchedule() {}

    public static boolean isEclipse(long dayTime) {
        return isEclipse(dayTime, PERIOD_FULL_MOONS);
    }

    public static boolean isEclipse(long dayTime, int periodFullMoons) {
        if (dayTime < 0L || periodFullMoons < 1) return false;
        if (LunarCalendar.moonPhase(dayTime) != 0) return false;
        long t = LunarCalendar.timeOfDay(dayTime);
        if (t < WINDOW_START || t >= WINDOW_END) return false;
        long fullMoonIndex = LunarCalendar.dayIndex(dayTime) / 8L;
        return fullMoonIndex % periodFullMoons == periodFullMoons - 1;
    }

    /**
     * The day index (dayTime / 24000) of the first full moon strictly after the current day.
     * Used for "stripped until the next full moon" (water spec 6, harming the koi).
     */
    public static long nextFullMoonDay(long dayTime) {
        long day = LunarCalendar.dayIndex(dayTime);
        return (Math.floorDiv(day, 8L) + 1L) * 8L;
    }
}
