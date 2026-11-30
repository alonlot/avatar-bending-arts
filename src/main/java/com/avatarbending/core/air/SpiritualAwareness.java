package com.avatarbending.core.air;

/**
 * Outputs of the attachment score (R-SPIRIT, R-FLIGHT). Pure. Plan 4B calls these from ability
 * casting and chi regen with a random roll in [0,1); nothing in Plan 4A wires them in.
 *
 * <p>"Weakened and unreliable" (Air spec line 97) is modelled as a band, not a flat factor: the
 * worse the attachment, the wider the spread between a good cast and a bad one.
 */
public final class SpiritualAwareness {
    public record Band(float regenMin, float regenMax, float cooldownMin, float cooldownMax,
                       float misfireChance) {}

    /** CONSTANT: below this, an airbender is perfectly reliable. */
    public static final float CALM_BELOW = 20f;
    /** CONSTANT: chi regen multiplier floor at maximum attachment. */
    public static final float WORST_REGEN_MIN = 0.3f;
    /** CONSTANT: chi regen multiplier ceiling at maximum attachment. */
    public static final float WORST_REGEN_MAX = 0.7f;
    /** CONSTANT: cooldown multiplier floor at maximum attachment (a good roll is still slower). */
    public static final float WORST_COOLDOWN_MIN = 1.2f;
    /** CONSTANT: cooldown multiplier ceiling at maximum attachment. */
    public static final float WORST_COOLDOWN_MAX = 2.0f;
    /** CONSTANT: misfire chance of a full-charge cast at maximum attachment. */
    public static final float WORST_MISFIRE = 0.45f;
    /** R-FLIGHT "no kills for a long window": three in-game days (3 x 24000 ticks / 20). */
    public static final int FLIGHT_KILL_WINDOW_SECONDS = 3600;

    private SpiritualAwareness() {}

    public static float severity(float attachment) {
        if (!Float.isFinite(attachment)) return 0f;
        float t = (attachment - CALM_BELOW) / (AirState.MAX_ATTACHMENT - CALM_BELOW);
        return Math.max(0f, Math.min(1f, t));
    }

    public static Band band(float attachment) {
        float t = severity(attachment);
        return new Band(lerp(1f, WORST_REGEN_MIN, t), lerp(1f, WORST_REGEN_MAX, t),
                lerp(1f, WORST_COOLDOWN_MIN, t), lerp(1f, WORST_COOLDOWN_MAX, t),
                WORST_MISFIRE * t);
    }

    public static float regenMultiplier(float attachment, float roll) {
        Band b = band(attachment);
        return lerp(b.regenMin(), b.regenMax(), clamp01(roll));
    }

    public static float cooldownMultiplier(float attachment, float roll) {
        Band b = band(attachment);
        return lerp(b.cooldownMin(), b.cooldownMax(), clamp01(roll));
    }

    /** Only charged casts misfire (line 97: "makes charged abilities misfire"). */
    public static boolean misfires(float attachment, float charge, float roll) {
        if (!(charge > 0f)) return false;
        float c = Math.min(1f, charge);
        return clamp01(roll) < band(attachment).misfireChance() * c;
    }

    /** R-FLIGHT, Air spec lines 507-509. Switches off the instant one valuable is carried or stored. */
    public static boolean canFlyUnassisted(int carriedUnits, int storedUnits,
                                           int secondsSinceLastKill, int clearedTiers) {
        return carriedUnits == 0 && storedUnits == 0
                && secondsSinceLastKill >= FLIGHT_KILL_WINDOW_SECONDS
                && clearedTiers >= AirState.TIER_COUNT;
    }

    public static boolean canFlyUnassisted(AirState s, int carriedUnits, int storedUnits) {
        return canFlyUnassisted(carriedUnits, storedUnits, s.getSecondsSinceLastKill(),
                s.clearedTierCount());
    }

    private static float lerp(float a, float b, float t) { return a + (b - a) * t; }

    private static float clamp01(float v) {
        if (!Float.isFinite(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
