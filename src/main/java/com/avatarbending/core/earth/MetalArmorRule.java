package com.avatarbending.core.earth;

/**
 * Metal armor (earth spec #13 shift: "metal armor from carried ingots or plates"): 2 armor
 * points per ingot-equivalent (iron 1, meteorite 2 - the canon sky metal bends more easily), at
 * most 4 equivalents. The metal is carried, not consumed (ruling P-24). Pure.
 */
public final class MetalArmorRule {
    public static final int MAX_EQUIVALENTS = 4;
    public static final int POINTS_PER_EQUIVALENT = 2;
    public static final int MAX_POINTS = MAX_EQUIVALENTS * POINTS_PER_EQUIVALENT;

    private MetalArmorRule() {}

    public static int points(int ironIngots, int meteoriteIngots) {
        long eq = (long) Math.max(0, ironIngots) + 2L * Math.max(0, meteoriteIngots);
        return (int) Math.min(eq, MAX_EQUIVALENTS) * POINTS_PER_EQUIVALENT;
    }

    public static float knockbackResistance(int points) {
        return Math.max(0, Math.min(points, MAX_POINTS)) * 0.05f;
    }
}
