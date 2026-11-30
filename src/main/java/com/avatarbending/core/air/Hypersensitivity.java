package com.avatarbending.core.air;

/**
 * Hypersensitivity geometry (Air spec line 98). Pure. Minecraft yaw: 0 faces +Z, 90 faces -X.
 * Numbers are CONSTANT.
 */
public final class Hypersensitivity {
    public static final float NONE_STRENGTH = 0.4f;
    public static final float FOREHEAD_STRENGTH = 0.7f;
    public static final float SHAVED_STRENGTH = 1.0f;
    public static final float INDOOR_FACTOR = 0.5f;
    public static final double BASE_RANGE = 4.0;
    public static final double RANGE_PER_STRENGTH = 12.0;
    /** Half of a 140-degree view cone. */
    public static final double FOV_HALF_ANGLE_DEGREES = 70.0;
    public static final int SCAN_INTERVAL_TICKS = 5;
    public static final int CUE_COOLDOWN_TICKS = 10;

    private Hypersensitivity() {}

    public static float strength(HeadStyle head, boolean indoors) {
        float base = switch (head == null ? HeadStyle.NONE : head) {
            case SHAVED -> SHAVED_STRENGTH;
            case FOREHEAD -> FOREHEAD_STRENGTH;
            case NONE -> NONE_STRENGTH;
        };
        return indoors ? base * INDOOR_FACTOR : base;
    }

    public static double range(float strength) {
        if (!Float.isFinite(strength)) return BASE_RANGE;
        return BASE_RANGE + RANGE_PER_STRENGTH * Math.max(0f, strength);
    }

    public static float bearingYawDegrees(double dx, double dz) {
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    public static float wrapDegrees(float degrees) {
        float w = degrees % 360f;
        if (w > 180f) w -= 360f;
        if (w <= -180f) w += 360f;
        return w;
    }

    /**
     * 0 = dead ahead, 180 = behind. Positive = to the viewer's right: Minecraft yaw increases
     * clockwise seen from above (facing +Z at yaw 0, the right hand points -X, which is yaw 90).
     */
    public static float relativeYawDegrees(float viewYaw, double dx, double dz) {
        return wrapDegrees(bearingYawDegrees(dx, dz) - viewYaw);
    }

    public static boolean outsideView(float relativeYaw) {
        return Math.abs(relativeYaw) > FOV_HALF_ANGLE_DEGREES;
    }

    public static boolean approaching(double vx, double vy, double vz, double toX, double toY, double toZ) {
        return vx * toX + vy * toY + vz * toZ > 0;
    }

    /** Below this speed (blocks/tick) a thing is resting, not incoming. CONSTANT. */
    public static final double MIN_THREAT_SPEED = 0.05;

    /** A real incoming threat: moving at all (NaN never is) and moving toward the airbender. */
    public static boolean incoming(double vx, double vy, double vz, double toX, double toY, double toZ) {
        double speedSq = vx * vx + vy * vy + vz * vz;
        if (!(speedSq >= MIN_THREAT_SPEED * MIN_THREAT_SPEED)) return false;
        return approaching(vx, vy, vz, toX, toY, toZ);
    }

    public static float intensity(float strength, double distance, double range) {
        if (!(range > 0) || !(distance >= 0) || distance >= range || !(strength > 0)) return 0f;
        float v = strength * (float) (1.0 - distance / range);
        return Math.max(0f, Math.min(1f, v));
    }
}
