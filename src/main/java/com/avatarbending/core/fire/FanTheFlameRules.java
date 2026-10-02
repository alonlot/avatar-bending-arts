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

    /**
     * Whether the passive may run at all: it is fire spread, so it obeys the {@code doFireTick}
     * game rule exactly like vanilla fire (a server that turned fire spread off must not have a
     * firebender quietly re-enable it).
     */
    public static boolean mayScan(boolean doFireTickRule) {
        return doFireTickRule;
    }

    /**
     * Whether one candidate air cell may receive a new fire. Never over an infiniburn base
     * (netherrack, magma... {@code dimensionType().infiniburn()}): fire there never burns out, so
     * "spreading" onto it would make a permanent flame; and never in a cell a living creature
     * occupies, which would otherwise set the bender (or a bystander) standing next to a flame alight.
     */
    public static boolean mayLight(boolean belowIsInfiniburn, boolean cellHoldsLivingEntity) {
        return !belowIsInfiniburn && !cellHoldsLivingEntity;
    }

    /** True on the ticks a firebender's passive pulses (once per {@link #PERIOD_TICKS}). */
    public static boolean isPulseTick(int tickCount) {
        return tickCount % PERIOD_TICKS == 0;
    }
}
