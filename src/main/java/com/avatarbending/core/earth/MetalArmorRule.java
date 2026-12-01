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

    /** Ticks after the status starts before the plates begin to close (the iron shards converge first). */
    public static final int ASSEMBLE_TICKS = 6;

    /**
     * How big the worn metal plates are drawn {@code ticksWorn} ticks after the armor formed: 0 until the shards
     * arrive, then a short clap-on with a small overshoot, then 1 for as long as the armor lasts.
     */
    public static float plateScale(float ticksWorn) {
        float t = (ticksWorn - ASSEMBLE_TICKS) / 3f;
        if (!(t > 0f)) return 0f;
        if (t >= 1f) return 1f + Math.max(0f, 0.12f * (1f - (t - 1f) / 2f));
        return t * 1.12f;
    }
}
