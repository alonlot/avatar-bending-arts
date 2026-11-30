package com.avatarbending.core.water;

/**
 * Healing's numbers (#14, water spec section 2 row 14). Pure: no Minecraft types.
 *
 * <p>The watery glove heals over a short channel instead of in one jump: the first pulse lands
 * when the water reaches the body, the rest follow every {@link #PULSE_TICKS} ticks while the
 * silvery-blue glow travels along the limbs. Canon limits are mechanical limits: health and three
 * named debuffs, nothing else (the class has no way to touch a bender's element at all - "it
 * cannot restore severed bending").
 */
public final class HealingRules {
    /** Ticks between two heal pulses of a channel. */
    public static final int PULSE_TICKS = 10;
    /** The glove's channel: a tap is short, a full hold is long. */
    public static final int MIN_CHANNEL_TICKS = 30;
    public static final int MAX_CHANNEL_TICKS = 90;
    /** Self-heal over a whole channel: tap and full hold. */
    public static final float SELF_TAP = 3f;
    public static final float SELF_FULL = 12f;
    /** Ally heal over a whole channel (R): canon healing is person to person, it is the stronger use. */
    public static final float ALLY_TAP = 5f;
    public static final float ALLY_FULL = 14f;
    /** "Both hands are submerged": healing with the hands in water heals half again as much. */
    public static final float IN_WATER_MULTIPLIER = 1.5f;
    /** Spirit Oasis water: one vial, a whole channel's worth times this. */
    public static final float SPIRIT_WATER_MULTIPLIER = 3f;

    private HealingRules() {}

    private static float clamp01(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }

    /** Ticks the glove (or an ally's glow) lasts at this charge. */
    public static int channelTicks(float charge) {
        return MIN_CHANNEL_TICKS + Math.round((MAX_CHANNEL_TICKS - MIN_CHANNEL_TICKS) * clamp01(charge));
    }

    /** Pulses in a channel of {@code ticks}: one at the start, then one every {@link #PULSE_TICKS}. */
    public static int pulses(int ticks) {
        return 1 + Math.max(0, ticks - 1) / PULSE_TICKS;
    }

    /**
     * Health restored over a whole channel.
     *
     * @param ally        R (heal a targeted ally) rather than the self glove
     * @param charge      the held charge 0..1
     * @param inWater     the healer's hands are in water
     * @param spiritWater a vial of Spirit Oasis water is poured into the glove
     * @param powerScale  the lunar / emotional construct scale ({@code WaterCast.Power.scale})
     */
    public static float total(boolean ally, float charge, boolean inWater, boolean spiritWater, float powerScale) {
        float c = clamp01(charge);
        float base = ally ? ALLY_TAP + (ALLY_FULL - ALLY_TAP) * c : SELF_TAP + (SELF_FULL - SELF_TAP) * c;
        if (inWater) base *= IN_WATER_MULTIPLIER;
        if (spiritWater) base *= SPIRIT_WATER_MULTIPLIER;
        float scale = Float.isFinite(powerScale) ? Math.max(0f, Math.min(2.5f, powerScale)) : 1f;
        return base * (0.75f + 0.25f * scale);
    }

    /** One pulse of a channel that restores {@code total} in {@code pulses} pulses. */
    public static float perPulse(float total, int pulses) {
        return pulses <= 0 ? 0f : Math.max(0f, total) / pulses;
    }

    /** Whether a pulse is due on construct tick {@code age} (0 = the tick the water reaches the body). */
    public static boolean pulseDue(int age) {
        return age >= 0 && age % PULSE_TICKS == 0;
    }

    /**
     * D5: healing reaches players and NPC allies, never a hostile. A tamed or neutral animal is an
     * ally; anything that is an enemy by nature is not, whoever it currently targets.
     */
    public static boolean mayHeal(boolean hostileByNature) {
        return !hostileByNature;
    }
}
