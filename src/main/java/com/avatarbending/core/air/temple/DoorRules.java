package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;

import java.util.Map;

/**
 * Spec 5 "Airbending-only doors as a real mechanic": a ring of horn-like pipes driven by a
 * sustained Air Blast; ANY_AIRBENDER and MASTER_ONLY tiers gated on masteryTier; the canon
 * mechanist's alternative is forced air by mechanism (four bellows). Spec 8: barred players find
 * sanctuary doors shut, by either route. Pure.
 */
public final class DoorRules {
    public enum Refusal { NONE, NOT_AIRBENDER, NOT_MASTER, BARRED }

    public static final float OPEN_AT = 1.0f;
    public static final float PER_PUSH = 0.34f;
    public static final float DECAY_PER_TICK = 0.005f;
    public static final int OPEN_TICKS = 200;
    public static final int BELLOWS_NEEDED = 4;
    public static final long BELLOWS_WINDOW = 100L;

    private DoorRules() {}

    public static Refusal bend(boolean masterOnly, boolean airbender, MasteryTier tier, boolean barred) {
        if (!airbender) return Refusal.NOT_AIRBENDER;
        if (masterOnly && barred) return Refusal.BARRED;
        if (masterOnly && tier != MasteryTier.MASTER) return Refusal.NOT_MASTER;
        return Refusal.NONE;
    }

    public static Refusal mechanism(boolean masterOnly, boolean barred) {
        return masterOnly && barred ? Refusal.BARRED : Refusal.NONE;
    }

    public static float charge(float current, float power) {
        if (!Float.isFinite(power)) return current;
        float p = Math.max(0f, Math.min(1f, power));
        return Math.min(1.5f, current + p * PER_PUSH);
    }

    public static float decay(float current) {
        return Math.max(0f, current - DECAY_PER_TICK);
    }

    /** pumps: bellows position (packed long) -> game tick it was last pumped. */
    public static boolean bellowsComplete(Map<Long, Long> pumps, long now) {
        int fresh = 0;
        for (long t : pumps.values()) if (now - t <= BELLOWS_WINDOW) fresh++;
        return fresh >= BELLOWS_NEEDED;
    }
}
