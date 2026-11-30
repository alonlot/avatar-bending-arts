package com.avatarbending.core.water;

/**
 * Water's chi, cost and construct multipliers — water spec section 1 chi conditions (stronger:
 * night, full-moon zenith, rain and snow, cold biomes, in or adjacent to water; weaker: hot/dry
 * biomes, nether, no source in range; negated: lunar eclipse) and passives "Lunar attunement",
 * "Lunar eclipse", "Rain and snow", "Water source proximity". Pure logic: WaterChiSampler gathers
 * the booleans from the world, exactly as FireChiSampler does for FireChiConditions.
 */
public final class WaterChiConditions {
    public static final float MIN_MULTIPLIER = 0.1f;
    public static final float MAX_MULTIPLIER = 3.0f;

    public static final float NIGHT_BONUS = 0.4f;
    public static final float FULL_MOON_BONUS = 0.6f;
    public static final float PRECIPITATION_BONUS = 0.3f;
    public static final float COLD_BIOME_BONUS = 0.15f;
    public static final float WATER_CONTACT_BONUS = 0.25f;
    public static final float OASIS_BLESSING_BONUS = 0.25f;
    public static final float NORTHERN_WARRIOR_BONUS = 0.2f;
    public static final float HOT_BIOME_PENALTY = 0.3f;
    public static final float NETHER_PENALTY = 0.5f;
    public static final float NO_SOURCE_PENALTY = 0.4f;

    public static final float FULL_MOON_COST_REDUCTION = 0.5f;
    public static final float NIGHT_CONSTRUCT_BONUS = 0.25f;
    public static final float FULL_MOON_CONSTRUCT_BONUS = 0.75f;

    private WaterChiConditions() {}

    /**
     * @param dayTime                     the level's day time (vanilla getDayTime)
     * @param northernWarriorArmorAtNight full Northern Water Warrior set worn AND it is night
     * @param eclipseStripped             the bender's own bending is stripped (koi harm, spec 6)
     */
    public record Inputs(long dayTime, boolean raining, boolean snowing, boolean coldBiome,
                         boolean hotBiome, boolean nether, boolean inOrAdjacentWater,
                         boolean anySourceInRange, boolean oasisBlessing,
                         boolean northernWarriorArmorAtNight, boolean eclipseStripped) {}

    public static boolean negated(Inputs in) {
        return negated(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    public static boolean negated(Inputs in, int periodFullMoons) {
        return in.eclipseStripped() || LunarEclipseSchedule.isEclipse(in.dayTime(), periodFullMoons);
    }

    public static float multiplier(Inputs in) {
        return multiplier(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    public static float multiplier(Inputs in, int periodFullMoons) {
        if (negated(in, periodFullMoons)) return 0f;
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));

        float m = 1f + NIGHT_BONUS * night + FULL_MOON_BONUS * fullness * night;
        if (in.raining() || in.snowing()) m += PRECIPITATION_BONUS;
        if (in.coldBiome()) m += COLD_BIOME_BONUS;
        if (in.inOrAdjacentWater()) m += WATER_CONTACT_BONUS;
        if (in.oasisBlessing()) m += OASIS_BLESSING_BONUS;
        if (in.northernWarriorArmorAtNight()) m += NORTHERN_WARRIOR_BONUS;
        if (in.hotBiome()) m -= HOT_BIOME_PENALTY;
        if (in.nether()) m -= NETHER_PENALTY;
        if (!in.anySourceInRange()) m -= NO_SOURCE_PENALTY;
        return clamp(m, MIN_MULTIPLIER, MAX_MULTIPLIER);
    }

    /** "At full moon, ability cost drops sharply": 0.5 at full-moon midnight, 1.0 by day. */
    public static float costMultiplier(Inputs in) {
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));
        return 1f - FULL_MOON_COST_REDUCTION * fullness * night;
    }

    public static float constructScale(Inputs in) {
        return constructScale(in, LunarEclipseSchedule.PERIOD_FULL_MOONS);
    }

    /** "Construct mass roughly doubles" at full moon; 0 during an eclipse — constructs collapse. */
    public static float constructScale(Inputs in, int periodFullMoons) {
        if (negated(in, periodFullMoons)) return 0f;
        float night = LunarCalendar.nightStrength(in.dayTime());
        float fullness = LunarCalendar.moonFullness(LunarCalendar.moonPhase(in.dayTime()));
        return 1f + NIGHT_CONSTRUCT_BONUS * night + FULL_MOON_CONSTRUCT_BONUS * fullness * night;
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }
}
