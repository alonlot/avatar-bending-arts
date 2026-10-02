package com.avatarbending.primitive;

/**
 * Per-tick particle budget for one sustained emitter (Plan 1D task F4). A sustained emitter's
 * {@code baseCount} means particles PER CLIENT TICK at 1.0x quality; this spreads the viewer's
 * fractional quality factor over time (0.25 x 1/tick = one particle every 4 ticks) so the TOTAL
 * over time scales exactly like a one-shot's. {@link VfxQuality#scaleParticles} cannot be reused
 * per tick: its "never round a positive base to zero" rule would make LOW emit a 1/tick base at
 * the full rate forever. Pure: no Minecraft types.
 */
public final class EmissionCarry {

    private double carry;

    /** @return how many particles to spawn this tick. */
    public int take(int baseCount, float qualityFactor) {
        if (baseCount <= 0 || !(qualityFactor > 0f)) return 0;
        carry += baseCount * (double) qualityFactor;
        int n = (int) Math.floor(carry + 1e-9); // tolerance: 0.55f summed 100x lands a hair under 55
        carry = Math.max(0.0, carry - n);
        return n;
    }

    public void reset() {
        carry = 0;
    }
}
