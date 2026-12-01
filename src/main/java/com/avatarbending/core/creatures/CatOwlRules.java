package com.avatarbending.core.creatures;

/**
 * The cat owl's pure rules (creatures spec 3.11): a nocturnal ambient flier. By day it perches
 * and sleeps; at night it flies between trees, hoots and hunts small prey. No Minecraft types.
 */
public final class CatOwlRules {
    /** Night: day time 13000 .. 23000 of the 24000-tick cycle (dusk to the first light). */
    public static final long NIGHT_START = 13000L;
    public static final long NIGHT_END = 23000L;
    /** Prey within this many blocks is hunted. */
    public static final double HUNT_RANGE = 16.0;
    /** Ticks between two hunts. */
    public static final int HUNT_COOLDOWN = 100;
    /** Ticks a startled owl stays awake by day. */
    public static final int ALARM_TICKS = 200;
    /** Ticks on open ground by day before it gives up looking for a perch and sleeps where it is. */
    public static final int GROUND_SLEEP_TICKS = 200;
    public static final float POUNCE_DAMAGE = 4.0f;

    private CatOwlRules() {}

    public static boolean isNight(long dayTime) {
        long t = Math.floorMod(dayTime, 24000L);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    /**
     * Whether the owl sleeps now: by day only, only when it has landed, never while startled; on a
     * perch (leaves or a log) at once, on open ground after it has failed to find one.
     */
    public static boolean shouldSleep(boolean night, boolean grounded, boolean onPerch, int alarmTicks, int groundTicks) {
        if (night || !grounded || alarmTicks > 0) return false;
        return onPerch || groundTicks >= GROUND_SLEEP_TICKS;
    }

    /** It hunts at night only, awake, and not right after a kill. */
    public static boolean mayHunt(boolean night, boolean sleeping, int cooldown) {
        return night && !sleeping && cooldown <= 0;
    }
}
