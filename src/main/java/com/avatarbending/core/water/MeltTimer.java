package com.avatarbending.core.water;

/**
 * Deviation D2: bent ice persists as real blocks and melts on a timer that scales with biome
 * temperature, keeping canon's hot-biome weakness meaningful. Frozen biomes (temperature at or
 * below vanilla's 0.15 snow line) never melt it. Pure.
 */
public final class MeltTimer {
    public static final float FROZEN_BIOME_THRESHOLD = 0.15f;
    /** Chosen so plains (0.8) melts in 6000 ticks: 3900 / (0.8 - 0.15) = 6000. */
    public static final double MELT_CONSTANT = 3900.0;
    public static final int MIN_MELT_TICKS = 600;
    public static final int MAX_FINITE_MELT_TICKS = 72000;
    public static final int PACKED_FACTOR = 3;

    private MeltTimer() {}

    /** @return ticks until the ice melts, or Integer.MAX_VALUE for never. */
    public static int meltTicks(float biomeTemperature, boolean packed) {
        if (!(biomeTemperature > FROZEN_BIOME_THRESHOLD)) return Integer.MAX_VALUE; // also NaN
        double excess = (double) biomeTemperature - (double) FROZEN_BIOME_THRESHOLD;
        long ticks = Math.round(MELT_CONSTANT / excess);
        ticks = Math.max(MIN_MELT_TICKS, Math.min(MAX_FINITE_MELT_TICKS, ticks));
        if (packed) ticks *= PACKED_FACTOR;
        return (int) ticks;
    }
}
