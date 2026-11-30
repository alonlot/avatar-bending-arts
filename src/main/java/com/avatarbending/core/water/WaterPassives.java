package com.avatarbending.core.water;

/**
 * Water spec 2.1 passives that are pure math. Plan A's WaterPassiveHandler applies healer's touch
 * and conductivity; Plan D's cast path applies arm dependence, emotional state and push/pull.
 * Pure: no Minecraft types.
 */
public final class WaterPassives {
    public static final float CONDUCTIVITY_MULTIPLIER = 1.75f;
    public static final float EMOTIONAL_THRESHOLD = 0.3f;
    public static final float MAX_EMOTIONAL_SCALE = 1.5f;
    public static final float MAX_ACCURACY_PENALTY_DEGREES = 12f;
    public static final float HEALERS_TOUCH_REGEN_PER_SECOND = 0.25f;
    public static final float HEALERS_TOUCH_CONSUME_BONUS = 1.0f;
    public static final double HEALERS_TOUCH_ALLY_RADIUS = 6.0;
    public static final int PUSH_PULL_WINDOW_TICKS = 60;
    public static final float PUSH_PULL_COST = 0.6f;
    public static final float PUSH_PULL_DAMAGE = 1.4f;

    private WaterPassives() {}

    /**
     * "Arm dependence": waterbending is "almost entirely dependent on the movement of the bender's
     * arms", so arm-bound, grappled or chi-blocked states disable everything except #3 shift
     * (water kick, D6), #9 Ice Sled and #10 Ice Breath.
     */
    public static boolean allowedWhileArmsBound(String abilityId) {
        if (abilityId == null) return false;
        return WaterIds.path(abilityId).equals("water_whip_kick")
                || WaterIds.inFamily(abilityId, "ice_sled")
                || WaterIds.inFamily(abilityId, "ice_breath");
    }

    /** "Conductivity": impure water conducts — how Mako beat Ming-Hua. Freezing removes it. */
    public static float conductivityMultiplier(boolean holdingLiquidConstruct) {
        return holdingLiquidConstruct ? CONDUCTIVITY_MULTIPLIER : 1.0f;
    }

    /** "Emotional state": below 30% health constructs grow, up to x1.5 at zero health. */
    public static float emotionalScale(float healthFraction) {
        return 1f + (MAX_EMOTIONAL_SCALE - 1f) * distress(healthFraction);
    }

    /** ... and accuracy degrades: extra aim spread in degrees, up to 12 at zero health. */
    public static float emotionalAccuracyPenalty(float healthFraction) {
        return MAX_ACCURACY_PENALTY_DEGREES * distress(healthFraction);
    }

    /** "Healer's touch": slow regeneration while standing in water and out of combat. */
    public static float healersTouchRegenPerSecond(boolean inWater, boolean inCombat) {
        return inWater && !inCombat ? HEALERS_TOUCH_REGEN_PER_SECOND : 0f;
    }

    /** "Healer's touch": a small bonus to food/potion effects for allies near a water bender. */
    public static float consumeHealBonus(boolean waterBenderNearby) {
        return waterBenderNearby ? HEALERS_TOUCH_CONSUME_BONUS : 0f;
    }

    /** "Push and pull": after a block or deflect with #4 or #12, the next attack costs less ... */
    public static float pushPullCostMultiplier(boolean windowOpen) {
        return windowOpen ? PUSH_PULL_COST : 1.0f;
    }

    /** ... and hits harder. */
    public static float pushPullDamageMultiplier(boolean windowOpen) {
        return windowOpen ? PUSH_PULL_DAMAGE : 1.0f;
    }

    /** 0 at or above the threshold, rising linearly to 1 at zero health. NaN counts as healthy. */
    private static float distress(float healthFraction) {
        if (Float.isNaN(healthFraction) || healthFraction >= EMOTIONAL_THRESHOLD) return 0f;
        float h = Math.max(0f, healthFraction);
        return (EMOTIONAL_THRESHOLD - h) / EMOTIONAL_THRESHOLD;
    }
}
