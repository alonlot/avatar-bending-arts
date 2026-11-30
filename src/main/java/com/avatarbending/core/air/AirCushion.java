package com.avatarbending.core.air;

/** Air cushion (Air spec line 100): "nearby falling entities are caught if chi allows". Pure. CONSTANT. */
public final class AirCushion {
    public static final double CATCH_RADIUS = 6.0;
    public static final float CATCH_CHI_COST = 3f;
    /** Vanilla fall damage starts after 3 blocks. */
    public static final float CATCH_MIN_FALL = 3f;

    private AirCushion() {}

    public static boolean worthCatching(float fallDistance) {
        return fallDistance >= CATCH_MIN_FALL;
    }

    /**
     * Would this landing hurt at all? Mirrors vanilla {@code LivingEntity.calculateFallDamage}:
     * {@code ceil((distance - 3 - jumpBoostLevels) * multiplier)}. A landing that deals 0 (a hay
     * bale or bed with multiplier 0, Jump Boost absorbing the drop) is not worth any chi.
     */
    public static boolean wouldHurt(float fallDistance, float damageMultiplier, int jumpBoostLevels) {
        if (!Float.isFinite(fallDistance) || !Float.isFinite(damageMultiplier)) return false;
        if (!worthCatching(fallDistance) || damageMultiplier <= 0f) return false;
        return (int) Math.ceil((fallDistance - CATCH_MIN_FALL - Math.max(0, jumpBoostLevels)) * damageMultiplier) > 0;
    }
}
