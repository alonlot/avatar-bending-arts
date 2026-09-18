package com.avatarbending.core.water;

/**
 * Moon and night arithmetic for water spec 2.1 "Lunar attunement": "the moon was the first
 * waterbender; power is stronger at night, at its absolute zenith during a full moon". Uses
 * vanilla's own moon formula so the sky and the mod always agree. Pure: no Minecraft types.
 */
public final class LunarCalendar {
    public static final long DAY_LENGTH = 24000L;
    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;
    public static final long MIDNIGHT = 18000L;

    private LunarCalendar() {}

    /** 0 = full moon, 4 = new moon. Byte-for-byte vanilla DimensionType.moonPhase(long). */
    public static int moonPhase(long dayTime) {
        return (int) (dayTime / DAY_LENGTH % 8L + 8L) % 8;
    }

    public static long timeOfDay(long dayTime) {
        return Math.floorMod(dayTime, DAY_LENGTH);
    }

    public static long dayIndex(long dayTime) {
        return Math.floorDiv(dayTime, DAY_LENGTH);
    }

    public static boolean isNight(long dayTime) {
        long t = timeOfDay(dayTime);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    public static boolean isFullMoonNight(long dayTime) {
        return isNight(dayTime) && moonPhase(dayTime) == 0;
    }

    /** 0 outside the night, rising linearly to 1 at midnight (18000) and back to 0 at 23000. */
    public static float nightStrength(long dayTime) {
        if (!isNight(dayTime)) return 0f;
        long t = timeOfDay(dayTime);
        float halfNight = (NIGHT_END - NIGHT_START) / 2f;
        return 1f - Math.abs(t - MIDNIGHT) / halfNight;
    }

    /** 1 at the full moon (phase 0), 0 at the new moon (phase 4); vanilla's brightness table. */
    public static float moonFullness(int phase) {
        int p = Math.floorMod(phase, 8);
        return 1f - Math.min(p, 8 - p) / 4f;
    }
}
