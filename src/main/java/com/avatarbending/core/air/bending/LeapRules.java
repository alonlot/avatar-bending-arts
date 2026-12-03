package com.avatarbending.core.air.bending;

/**
 * The air-boosted high leap of a Wind Run (show: Aang leaps roof to roof, about three times his
 * height up and several blocks across, and lands soft). Pure: numbers and the vanilla flight model
 * only, so the height and the range are unit-tested.
 *
 * <p>Vanilla flight per tick (LivingEntity.travel): the position moves by the velocity, then the
 * vertical speed becomes {@code (vy - 0.08) * 0.98} and the horizontal speed drops to 0.91 of itself.
 * A plain jump ({@link #JUMP_VY}) peaks at about 1.25 blocks; the leap's take-off speed is chosen for
 * about three times that.
 */
public final class LeapRules {
    /** Vanilla's jump take-off speed (blocks/tick) and gravity per tick. */
    public static final double JUMP_VY = 0.42;
    public static final double GRAVITY = 0.08;
    /** CONSTANT: the leap's take-off speeds: straight up and along the look (blocks/tick). */
    public static final double LEAP_VY = 0.75;
    public static final double LEAP_FORWARD = 0.78;
    /** CONSTANT: chi per leap (a Wind Run costs 8) and the wait before the next leap (ticks). */
    public static final float LEAP_CHI = 8f;
    public static final int LEAP_COOLDOWN = 30;
    /** CONSTANT: the fall protection lasts at most this long (ticks) and this many ticks past the landing. */
    public static final int MAX_LEAP_TICKS = 80;
    public static final int LANDING_GRACE_TICKS = 6;
    /** CONSTANT: a leap is "landed" only this many ticks after the take-off (the feet are still on the ground at first). */
    public static final int MIN_AIR_TICKS = 4;

    private LeapRules() {}

    /** The highest point above the take-off (blocks) of a body leaving at {@code vy}. */
    public static double apex(double vy) {
        double y = 0, peak = 0, v = vy;
        for (int t = 0; t < 400 && (t == 0 || y > 0); t++) {
            y += v;
            peak = Math.max(peak, y);
            v = (v - GRAVITY) * 0.98;
        }
        return peak;
    }

    /** Ticks until a body leaving at {@code vy} is back at the take-off height. */
    public static int ticksAloft(double vy) {
        double y = 0, v = vy;
        int t = 0;
        do {
            y += v;
            v = (v - GRAVITY) * 0.98;
            t++;
        } while (y > 0 && t < 400);
        return t;
    }

    /** Horizontal distance (blocks) covered in {@code ticks} by a body leaving at {@code vh} (air drag 0.91). */
    public static double range(double vh, int ticks) {
        double x = 0, v = vh;
        for (int t = 0; t < ticks; t++) {
            x += v;
            v *= 0.91;
        }
        return x;
    }

    /** True when a leap may start: enough chi (or none needed), the cooldown over, and not already leaping. */
    public static boolean mayLeap(float chi, boolean free, long now, long lastLeap, boolean leaping) {
        if (leaping) return false;
        if (!free && chi < LEAP_CHI) return false;
        return now - lastLeap >= LEAP_COOLDOWN;
    }

    /** True while a leap that began at {@code start} still protects its bender from a fall at {@code now}. */
    public static boolean protects(long now, long start, long landedAt) {
        if (landedAt >= 0) return now <= landedAt + LANDING_GRACE_TICKS;
        return now - start <= MAX_LEAP_TICKS;
    }
}
