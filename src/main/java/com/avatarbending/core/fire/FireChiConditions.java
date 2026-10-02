package com.avatarbending.core.fire;

/**
 * Fire's chi multiplier - Fire spec chi conditions: stronger by day (peak at noon), in hot/dry
 * biomes, near lava or fire, in the Nether; weaker by night, in rain or snow, in cold biomes,
 * standing in water, at a full moon; negated during a solar eclipse. Pure logic: no Minecraft
 * types, so it is unit testable - FireChiSampler gathers these booleans from the world.
 */
public final class FireChiConditions {
    public static final float MIN_MULTIPLIER = 0.05f;
    public static final float MAX_MULTIPLIER = 3.0f;

    /** The world is sampled once per this many ticks (the 343-block fire scan is not free). */
    public static final int SAMPLE_PERIOD_TICKS = 10;

    private FireChiConditions() {}

    /** @param sunHeight -1 (midnight) to 1 (solar noon). */
    public record Inputs(float sunHeight, boolean hotBiome, boolean coldBiome,
                          boolean nearFireOrLava, boolean isNether, boolean isRaining,
                          boolean isSnowing, boolean inWater, boolean isFullMoon,
                          boolean isSolarEclipse, boolean breathOfFireActive) {}

    public static float multiplier(Inputs in) {
        if (in.isSolarEclipse()) return 0f;

        float m = 1f + 0.5f * clamp(in.sunHeight(), -1f, 1f);

        if (in.hotBiome()) m += 0.3f;
        if (in.coldBiome() && !in.breathOfFireActive()) m -= 0.3f;
        if (in.nearFireOrLava()) m += 0.25f;
        if (in.isNether()) m += 0.5f;
        if (in.isRaining() && !in.breathOfFireActive()) m -= 0.3f;
        if (in.isSnowing() && !in.breathOfFireActive()) m -= 0.3f;
        if (in.inWater() && !in.breathOfFireActive()) m -= 0.4f;
        if (in.isFullMoon()) m -= 0.3f;

        return clamp(m, MIN_MULTIPLIER, MAX_MULTIPLIER);
    }

    /**
     * Whether the full-moon chi penalty applies. The penalty is the moon's: it needs a sky (the
     * Nether and the End have no moon cycle at all - {@code getMoonPhase()} still reads the overworld
     * calendar there) and it needs NIGHT ({@code sunHeight < 0}); on the full-moon day the moon is not
     * up in daylight. Ruling R-SUNLESS (Plan 1D final review).
     *
     * @param hasSkyLight    the dimension has a sun/moon cycle ({@code dimensionType().hasSkyLight()})
     * @param moonPhaseIsFull the calendar's moon phase is the full moon (phase 0)
     * @param sunHeight      -1 (midnight) to 1 (noon), see {@link FireSunClock#sunHeight}
     */
    public static boolean fullMoonPenaltyApplies(boolean hasSkyLight, boolean moonPhaseIsFull, float sunHeight) {
        return hasSkyLight && moonPhaseIsFull && sunHeight < 0f;
    }

    /** Solar attunement's damage-side scalar: "chi and damage scale with sun height; zero during a solar eclipse." */
    public static float solarDamageMultiplier(float sunHeight, boolean isSolarEclipse) {
        if (isSolarEclipse) return 0f;
        return 1f + 0.25f * clamp(sunHeight, -1f, 1f);
    }

    /** True on the ticks the world should be sampled and chi regenerated (every {@link #SAMPLE_PERIOD_TICKS}). */
    public static boolean isSampleTick(int tickCount) {
        return tickCount % SAMPLE_PERIOD_TICKS == 0;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
