package com.avatarbending.primitive;

/**
 * How the charge-loop fist embers build up while a bending key is held (Plan 1C Task 6, ruling
 * P18). Pure; the client cue ({@code client/vfx/ChargeEmberCue}) asks it how many embers to spawn
 * this client tick and how big they are, then applies the viewer's own {@link VfxQuality}.
 *
 * <p>Deliberately sparse: this is a cue that a hold is building, not an effect. One ember every
 * other tick at the start, one per tick from a third of the way to full charge, two per tick from
 * two thirds.
 */
public final class ChargeEmberRamp {
    private ChargeEmberRamp() {}

    /** 0..1 progress to a full charge; 0 for a non-positive hold, 1 at and beyond the maximum. */
    public static float progress(int heldTicks, int maxChargeTicks) {
        if (heldTicks <= 0 || maxChargeTicks <= 0) return 0f;
        return Math.min(1f, heldTicks / (float) maxChargeTicks);
    }

    /** Embers to spawn this tick, before quality scaling. 0 on the very first tick of a hold. */
    public static int count(int heldTicks, int maxChargeTicks) {
        if (heldTicks <= 0) return 0;
        float p = progress(heldTicks, maxChargeTicks);
        if (p >= 2f / 3f) return 2;
        if (p >= 1f / 3f) return 1;
        return heldTicks % 2 == 0 ? 1 : 0;
    }

    /** Particle scale: small at the start of a hold, a little larger at full charge. */
    public static float scale(int heldTicks, int maxChargeTicks) {
        return 0.25f + 0.2f * progress(heldTicks, maxChargeTicks);
    }
}
