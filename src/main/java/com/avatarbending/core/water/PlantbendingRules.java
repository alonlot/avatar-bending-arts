package com.avatarbending.core.water;

/**
 * Plantbending's numbers (#15, water spec section 2 row 15; D4, D11). Pure: no Minecraft types.
 *
 * <p>Seize (L) binds harder the more plant matter stands around the target - vines, leaves, kelp
 * and roots all join the grip. Hold L raises Huu's vine construct; its life grows with the hold.
 * Drain (R) pulls the water out of real plants, roughly one charge of water per three plants.
 */
public final class PlantbendingRules {
    /** How far around the target plants are seized (blocks). */
    public static final int SEIZE_RADIUS = 4;
    /** How far around the bender plants are drained (blocks). */
    public static final int DRAIN_RADIUS = 5;
    /** Most plants one drain withers. */
    public static final int DRAIN_CAP = 12;
    /** Plants a single drain needs per charge of water. */
    public static final int PLANTS_PER_CHARGE = 3;
    /** Seize reach along the bender's gaze. */
    public static final double SEIZE_REACH = 16;
    public static final int BIND_MIN_TICKS = 40;
    public static final int BIND_MAX_TICKS = 100;
    /** Most plants that take visible part in a seize (each sends a vine to the target). */
    public static final int MAX_VINES = 8;
    /** Huu's vine construct: a full hold lasts this long; a bare hold half of it. */
    public static final int VINE_FULL_LIFE_TICKS = 600;

    private PlantbendingRules() {}

    private static float clamp01(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }

    /** How long the vines hold their target at this charge. */
    public static int bindTicks(float charge) {
        return BIND_MIN_TICKS + Math.round((BIND_MAX_TICKS - BIND_MIN_TICKS) * clamp01(charge));
    }

    /**
     * Slowness amplifier of the bind: 2 with a single plant, up to 5 (rooted in place) when the
     * target stands in a thicket; 0 plants means no bind at all (-1).
     */
    public static int bindAmplifier(int plantsAround) {
        if (plantsAround <= 0) return -1;
        return Math.min(5, 1 + (plantsAround + 1) / 2);
    }

    /** Water (skin charges or held-mass volume) a drain of {@code withered} plants yields. */
    public static int waterFromPlants(int withered) {
        if (withered <= 0) return 0;
        return Math.max(1, withered / PLANTS_PER_CHARGE);
    }

    /** Huu's vine construct life at this charge (a hold is at least the hold threshold). */
    public static int vineLifeTicks(float charge) {
        return Math.round(VINE_FULL_LIFE_TICKS * (0.5f + 0.5f * clamp01(charge)));
    }
}
