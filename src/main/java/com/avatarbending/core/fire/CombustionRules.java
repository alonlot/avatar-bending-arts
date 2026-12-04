package com.avatarbending.core.fire;

/**
 * Pure rules of Combustion Bending, the rare firebending sub-family: a held charge at the forehead,
 * a thin streak to the aim point and a very large explosion there. Minecraft-free so every number and
 * the misfire rule is unit-tested; the abilities and the client look read the same constants.
 *
 * <p>The weakness of the art: while the charge is held, a hit on the bender or water on the head
 * makes the blast go off at the head ({@link #misfires}).
 */
public final class CombustionRules {
    private CombustionRules() {}

    /** Family root id. */
    public static final String FAMILY = "avatarbending:combustion";
    public static final String SPARK = "avatarbending:combustion_spark";

    // ---- charge (server ticks held) ----
    /** Shortest hold that fires the main blast; a release before it only fizzles. */
    public static final int MIN_CHARGE_TICKS = 12;
    /** Hold at which the glow and rings are at full strength. */
    public static final int FULL_CHARGE_TICKS = 15;
    /** Shortest hold of the quick spark. */
    public static final int SPARK_MIN_CHARGE_TICKS = 6;

    // ---- the shot ----
    /** Longest streak, in blocks. */
    public static final double MAX_RANGE = 40.0;
    /** Ticks the streak stays visible. */
    public static final int STREAK_TICKS = 3;

    public static final double RADIUS = 3.5;
    public static final double SPARK_RADIUS = 1.5;
    public static final double MISFIRE_RADIUS = 2.0;

    public static final float DAMAGE = 18f;
    public static final float SPARK_DAMAGE = 6f;
    /** A misfire hurts the caster for a third of the main damage. */
    public static final float MISFIRE_DAMAGE = DAMAGE / 3f;

    /** Damage at the very edge of the blast, as a share of the centre value. */
    public static final float EDGE_DAMAGE_SHARE = 0.35f;

    public static final int FIRE_SECONDS = 5;
    public static final int SPARK_FIRE_SECONDS = 2;

    public static final double KNOCKBACK = 1.6;
    public static final double SPARK_KNOCKBACK = 0.7;

    // ---- cost and cooldown (ticks) ----
    public static final float CHI_COST = 22f;
    public static final float SPARK_CHI_COST = 6f;
    public static final int COOLDOWN_TICKS = com.avatarbending.ability.fire.FireTimings.cooldown(FAMILY);
    public static final int SPARK_COOLDOWN_TICKS = com.avatarbending.ability.fire.FireTimings.cooldown(SPARK);
    /** A misfire uses the full cooldown. */
    public static final int MISFIRE_COOLDOWN_TICKS = COOLDOWN_TICKS;

    // ---- animation ----
    /** Seconds into the release clip at which the streak leaves (the head snap); equals the clip's strike keyframe. */
    public static final float STRIKE_SECONDS = com.avatarbending.ability.fire.FireTimings.COMBUSTION_STRIKE_SECONDS;
    public static final int STRIKE_TICKS = Math.round(STRIKE_SECONDS * 20f);

    // ---- blocks ----
    /** Most blocks one main blast may break when griefing is allowed. */
    public static final int BLOCK_BUDGET = 60;
    public static final int SPARK_BLOCK_BUDGET = 8;

    /** The misfire rule: only while charging; any damage to the caster, or the head in water (rain does not count). */
    public static boolean misfires(boolean charging, boolean tookDamage, boolean headInWater) {
        return charging && (tookDamage || headInWater);
    }

    /** True once a hold of {@code ticksHeld} may fire the main blast. */
    public static boolean mainCharged(int ticksHeld) {
        return ticksHeld >= MIN_CHARGE_TICKS;
    }

    /** True once a hold of {@code ticksHeld} may fire the spark. */
    public static boolean sparkCharged(int ticksHeld) {
        return ticksHeld >= SPARK_MIN_CHARGE_TICKS;
    }

    /** Glow strength 0..1 of the charge visuals for a hold of {@code ticksHeld}. */
    public static float glow(int ticksHeld) {
        return Math.max(0f, Math.min(1f, ticksHeld / (float) FULL_CHARGE_TICKS));
    }

    /** Ticks held for a charge fraction measured on the shared 30 tick clock (rounded, never negative). */
    public static int ticksOf(float charge, int maxChargeTicks) {
        return Math.max(0, Math.round(charge * maxChargeTicks));
    }

    /** Damage at {@code distance} from the centre: full at the centre, {@link #EDGE_DAMAGE_SHARE} at the edge, 0 beyond. */
    public static float damageAt(double distance, double radius, float centreDamage) {
        if (distance >= radius || radius <= 0) return 0f;
        double t = Math.max(0.0, distance) / radius;
        return (float) (centreDamage * (1.0 - (1.0 - EDGE_DAMAGE_SHARE) * t));
    }

    /** Knockback strength at {@code distance}: full at the centre, 0 at the edge. */
    public static double knockbackAt(double distance, double radius, double centreKnockback) {
        if (distance >= radius || radius <= 0) return 0.0;
        return centreKnockback * (1.0 - Math.max(0.0, distance) / radius);
    }

    /** Seconds as a float for a tick count. */
    public static float seconds(int ticks) {
        return ticks / 20f;
    }
}
