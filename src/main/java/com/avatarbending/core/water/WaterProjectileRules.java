package com.avatarbending.core.water;

/**
 * The pure numbers of a thrown body of water or ice ({@code entity.water.WaterProjectileConstruct}):
 * how hard it hits by phase (D1 brittleness), how wide it sweeps and shoves by size, how much a
 * blast splashes the creatures around its target, and how long a snowball chills. No Minecraft
 * types (Plan D purity rule).
 */
public final class WaterProjectileRules {
    /** Ice hits harder than water ("frozen constructs become hard, heavy, block-damaging"). */
    public static final float ICE_IMPACT_BONUS = 1.25f;
    /** Fraction of the impact a blast deals to each creature caught in its splash. */
    public static final float SPLASH_FRACTION = 0.6f;
    public static final double MAX_HIT_RADIUS = 3.0;
    public static final float MAX_KNOCKBACK = 3f;
    /** Snowball chill: frozen ticks added per hit, and how far past "fully frozen" it may push. */
    public static final int SNOWBALL_CHILL_TICKS = 60;
    public static final int SNOWBALL_CHILL_OVERSHOOT = 20;

    private WaterProjectileRules() {}

    /**
     * Damage dealt on a direct hit. Liquid: {@code damage}. Ice: {@code damage * 1.25}, scaled by the
     * D1 brittleness ({@code 1 - brittleness / 2}: Novice ice, brittleness 1, hits at 62.5%).
     * Brittleness is clamped to [0, 1]; NaN counts as the most brittle. Never negative.
     */
    public static float impactDamage(float damage, boolean ice, float brittleness) {
        float d = Float.isFinite(damage) ? Math.max(0f, damage) : 0f;
        if (!ice) return d;
        float b = Float.isNaN(brittleness) ? 1f : Math.max(0f, Math.min(1f, brittleness));
        return d * ICE_IMPACT_BONUS * (1f - b * 0.5f);
    }

    /** Damage to each other creature inside a blast's splash. */
    public static float splashDamage(float impactDamage) {
        return Math.max(0f, impactDamage) * SPLASH_FRACTION;
    }

    /** A bigger mass shoves harder: {@code base * max(1, size)}, capped. */
    public static float knockback(float base, float size) {
        float s = Float.isFinite(size) ? Math.max(1f, size) : 1f;
        return Math.min(MAX_KNOCKBACK, Math.max(0f, base) * s);
    }

    /** A bigger mass sweeps a wider path: {@code base * max(1, size)}, capped. */
    public static double hitRadius(double base, float size) {
        float s = Float.isFinite(size) ? Math.max(1f, size) : 1f;
        return Math.min(MAX_HIT_RADIUS, Math.max(0.0, base) * s);
    }

    /** A blast's splash reaches this far around the creature it struck. */
    public static double splashReach(float size) {
        float s = Float.isFinite(size) ? Math.max(1f, size) : 1f;
        return Math.min(MAX_HIT_RADIUS, 1.5 * s);
    }

    /**
     * Frozen ticks after a snowball hit: {@code current + 60}, but never past
     * {@code required + 20} (vanilla's powder-snow freeze ceiling idea); never lowers it.
     */
    public static int snowballChill(int currentFrozenTicks, int requiredToFreeze) {
        int cur = Math.max(0, currentFrozenTicks);
        int cap = Math.max(0, requiredToFreeze) + SNOWBALL_CHILL_OVERSHOOT;
        return Math.max(cur, Math.min(cap, cur + SNOWBALL_CHILL_TICKS));
    }

    /** Vertical speed after one tick of a projectile's own gravity (blocks/tick, down is negative). */
    public static double fall(double verticalSpeed, double gravity) {
        return verticalSpeed - Math.max(0.0, gravity);
    }
}
