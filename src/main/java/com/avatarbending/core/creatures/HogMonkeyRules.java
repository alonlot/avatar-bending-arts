package com.avatarbending.core.creatures;

/** Pure rules of the hog monkey (creatures spec 3.12): its bounding leap, panic and leap pacing. */
public final class HogMonkeyRules {
    /** Horizontal speed of a leap, blocks per tick. */
    public static final double LEAP_SPEED = 0.42;
    /** Upward speed of a leap, blocks per tick. */
    public static final double LEAP_LIFT = 0.48;
    public static final int LEAP_COOLDOWN_MIN = 50;
    public static final int LEAP_COOLDOWN_MAX = 140;
    /** Walk speed multiplier while panicking after being hurt. */
    public static final double PANIC_SPEED = 1.7;
    public static final double WANDER_SPEED = 0.8;

    private HogMonkeyRules() {}

    /** Horizontal leap velocity {x, z} for a body yaw in degrees (0 faces +z, 90 faces -x, like vanilla). */
    public static double[] leapDirection(float yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        return new double[]{-Math.sin(yaw) * LEAP_SPEED, Math.cos(yaw) * LEAP_SPEED};
    }

    /** Ticks until the next leap for a random roll in [0, 1). */
    public static int nextLeapCooldown(double roll) {
        double r = Math.max(0.0, Math.min(0.999999, roll));
        return LEAP_COOLDOWN_MIN + (int) (r * (LEAP_COOLDOWN_MAX - LEAP_COOLDOWN_MIN + 1));
    }

    /** It leaps only from the ground, on the move, when its cooldown has run out. */
    public static boolean shouldLeap(boolean onGround, boolean moving, boolean climbing, int cooldown) {
        return onGround && moving && !climbing && cooldown <= 0;
    }

    /** Horizontal distance of a flat-ground leap (speed 0.91 air drag per tick, vanilla gravity 0.08). */
    public static double leapReach() {
        double vy = LEAP_LIFT, y = 0, x = 0, vx = LEAP_SPEED;
        for (int tick = 0; tick < 100; tick++) {
            y += vy;
            x += vx;
            vy = (vy - 0.08) * 0.98;
            vx *= 0.91;
            if (y <= 0 && vy < 0) break;
        }
        return x;
    }
}
