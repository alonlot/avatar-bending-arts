package com.avatarbending.core.fire;

/**
 * The pure tuning and gating of the "fan the flame" passive (see FanTheFlameHandler): how
 * often a firebender's surroundings are scanned, how far, and how much fire one pulse may add.
 * No Minecraft types, so it is unit testable.
 */
public final class FanTheFlameRules {
    public static final int RADIUS = 5;
    public static final int PERIOD_TICKS = 40;
    /** Hard cap on NEW fire blocks one pulse may place (the per-call block budget). */
    public static final int MAX_SPREAD_PER_PULSE = 2;

    private FanTheFlameRules() {}

    /** True on the ticks a firebender's passive pulses (once per {@link #PERIOD_TICKS}). */
    public static boolean isPulseTick(int tickCount) {
        return tickCount % PERIOD_TICKS == 0;
    }
}
