package com.avatarbending.core.earth;

/**
 * Earth's chi conditions — earth spec 1 ("Stronger / Weaker / Negated") and the passives table
 * (Ground contact, Bare feet, Spring, Metal enclosure, Lack of need for precision). Pure; the
 * numbers are tuning and are justified in Plan 3A Task 2's table.
 */
public final class EarthChiConditions {
    public static final float BENDABLE_GROUND = 1.0f;
    public static final float REDUCED_GROUND = 0.6f;
    public static final float OTHER_GROUND = 0.8f;
    public static final float OVER_WATER = 0.4f;
    public static final float AIRBORNE = 0.25f;
    public static final float BAREFOOT_BONUS = 0.25f;
    public static final float SPRING_BONUS = 0.25f;
    public static final float STONE_BIOME_BONUS = 0.15f;
    public static final float UNDERGROUND_BONUS = 0.15f;
    public static final float MAX_MULTIPLIER = 2.0f;

    public static final float RANGE_BENDABLE = 1.0f;
    public static final float RANGE_REDUCED = 0.75f;
    public static final float RANGE_OTHER = 0.9f;
    public static final float RANGE_WATER = 0.6f;
    public static final float RANGE_AIRBORNE = 0.5f;
    public static final float RANGE_BAREFOOT_BONUS = 0.15f;

    /** Spring's "flat chi" bonus, added to max chi by 3B's wiring (default max chi is 100). */
    public static final float SPRING_MAX_CHI_BONUS = 10f;

    private EarthChiConditions() {}

    /** Canon: bending is negated inside a metal barrier; metalbenders are exempt, but nobody
     *  bends purified metal (platinum = netherite). A mixed iron/netherite cage negates only
     *  non-metalbenders, because a metalbender can bend the iron parts. */
    public static boolean negated(EarthGround g) {
        if (g.enclosedInPlatinum()) return true;
        return g.enclosedInMetal() && !g.metalbender();
    }

    public static float regenMultiplier(EarthGround g) {
        if (negated(g)) return 0f;
        float m = baseRegen(g);
        if (g.groundIsBendable() && g.earthContact()) m += BAREFOOT_BONUS;
        if (g.spring()) m += SPRING_BONUS;
        if (g.stoneBiome()) m += STONE_BIOME_BONUS;
        if (g.underground()) m += UNDERGROUND_BONUS;
        return Math.min(MAX_MULTIPLIER, m);
    }

    public static float rangeMultiplier(EarthGround g) {
        if (negated(g)) return 0f;
        float r;
        if (g.groundIsBendable()) {
            r = RANGE_BENDABLE;
        } else {
            r = switch (g.kind()) {
                case WOOD, WOOL, GLASS, ICE, METAL -> RANGE_REDUCED;
                case WATER -> RANGE_WATER;
                case AIR -> RANGE_AIRBORNE;
                case OTHER, NATURAL, SAND -> RANGE_OTHER;
            };
        }
        // True bare feet only: the palm recovery restores chi, not reach.
        if (g.groundIsBendable() && g.barefoot()) r += RANGE_BAREFOOT_BONUS;
        return r;
    }

    /** Canon strength "lack of need for precision": unlike fire's proper form, earth takes no
     *  accuracy penalty while sprinting or turning. Always 1. */
    public static float accuracyMultiplier(boolean sprinting, boolean turning) {
        return 1.0f;
    }

    public static float maxChiBonus(EarthGround g) {
        return g.spring() ? SPRING_MAX_CHI_BONUS : 0f;
    }

    private static float baseRegen(EarthGround g) {
        if (g.groundIsBendable()) return BENDABLE_GROUND;
        return switch (g.kind()) {
            case WOOD, WOOL, GLASS, ICE, METAL -> REDUCED_GROUND;
            case WATER -> OVER_WATER;
            case AIR -> AIRBORNE;
            case OTHER, NATURAL, SAND -> OTHER_GROUND; // NATURAL/SAND never reach here
        };
    }
}
