package com.avatarbending.core.air.bending;

import com.avatarbending.core.air.SpiritualAwareness;

/**
 * Spiritual awareness applied to one cast and one regen sample (R-SPIRIT, ruling
 * R4B-SPIRIT-WIRING). Pure. "Weakened and unreliable" (air spec, passives table) is 4A's band;
 * this class only decides how a cast and a regen sample use it.
 */
public final class AirCastGate {
    private AirCastGate() {}

    /** The cooldown actually applied: the base stretched by the band, never shorter than the base. */
    public static int cooldownTicks(int base, float attachment, float roll) {
        if (base <= 0) return base;
        float m = SpiritualAwareness.cooldownMultiplier(finite(attachment), finite(roll));
        return Math.max(base, Math.round(base * m));
    }

    /** Only charged casts misfire (spec: "makes charged abilities misfire"). */
    public static boolean misfires(float attachment, float charge, float roll) {
        return SpiritualAwareness.misfires(finite(attachment), finite(charge), finite(roll));
    }

    /**
     * One regen sample's multiplier: element conditions (4A AirChiConditions, already floored and
     * capped) x the unreliability band x (1 + clothing chi bonus). Never zero for a finite
     * conditions value - air has no negation row (spec 1).
     */
    public static float regenMultiplier(float conditions, float attachment, float roll, float clothingChiRegen) {
        float c = Float.isFinite(conditions) && conditions > 0f ? conditions : 1f;
        float bonus = Float.isFinite(clothingChiRegen) ? Math.max(0f, clothingChiRegen) : 0f;
        return c * SpiritualAwareness.regenMultiplier(finite(attachment), finite(roll)) * (1f + bonus);
    }

    private static float finite(float v) { return Float.isFinite(v) ? v : 0f; }
}
