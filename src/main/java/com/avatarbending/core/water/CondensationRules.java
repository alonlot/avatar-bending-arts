package com.avatarbending.core.water;

/**
 * The numbers of the two condensation techniques (spec rows 5 and 10, passive "water source
 * proximity": away from every source only these two work, by condensation). Pure: no Minecraft
 * types, JUnit-tested.
 *
 * <ul>
 *   <li>#5 Ice Claws: the rake's reach and damage, the darts' fan, the ice gauntlet's parry (a
 *       sheath that cuts a melee blow to {@link #PARRY_FACTOR} and cracks after
 *       {@link #GAUNTLET_PARRIES} blocks).</li>
 *   <li>#10 Ice Breath: the freezing cone's chill (vanilla freeze ticks, so the target shakes and
 *       frosts over like powder snow), the held breath's mist, the steam screen's size from the
 *       water it boiled, the condensation refill.</li>
 * </ul>
 */
public final class CondensationRules {
    private CondensationRules() {}

    // ------------------------------------------------------------------ #5 Ice Claws

    /** The rake reaches a little past a fist (Hama's claws are close work). */
    public static final double CLAW_REACH = 3.5;
    public static final float CLAW_DAMAGE = 4f;
    /** Three darts, this many degrees apart. */
    public static final int DART_COUNT = 3;
    public static final float DART_SPREAD_DEGREES = 5f;
    /** The sheath lasts ten seconds... */
    public static final int GAUNTLET_TICKS = 200;
    /** ...or until it has turned this many blows. */
    public static final int GAUNTLET_PARRIES = 3;
    /** A parried melee blow keeps this fraction of its damage. */
    public static final float PARRY_FACTOR = 0.4f;
    /** The attacker is shoved back this hard when the blow is turned. */
    public static final double PARRY_SHOVE = 0.6;

    /** Yaw offset of dart {@code index} (0-based) of {@link #DART_COUNT}: a symmetric fan around the aim. */
    public static float dartYawOffset(int index) {
        int i = Math.max(0, Math.min(DART_COUNT - 1, index));
        return (i - (DART_COUNT - 1) / 2f) * DART_SPREAD_DEGREES;
    }

    /** The damage a parried blow still deals (non-finite or negative becomes 0). */
    public static float parried(float amount) {
        if (!Float.isFinite(amount) || amount <= 0f) return 0f;
        return amount * PARRY_FACTOR;
    }

    /** Parries left after one more block (never below 0). */
    public static int parriesAfterBlock(int left) { return Math.max(0, left - 1); }

    // ------------------------------------------------------------------ #10 Ice Breath

    public static final double BREATH_RANGE = 6;
    public static final double BREATH_HALF_ANGLE = 25;
    /** Water surfaces one breath can freeze. */
    public static final int BREATH_FREEZE_BUDGET = 12;
    /** Freeze ticks one breath adds to a creature in the cone. */
    public static final int BREATH_CHILL = 100;
    /**
     * Freeze ticks the mist adds each tick to a creature inside it. Vanilla thaws 2 a tick outside
     * powder snow, so the net is +4: a creature standing in the mist freezes solid in ~2 seconds.
     */
    public static final int MIST_CHILL_PER_TICK = 6;
    public static final double MIST_RADIUS = 3;
    public static final int MIST_TICKS = 100;
    public static final int STEAM_TICKS = 160;
    /** Sources the steam screen may boil. */
    public static final int STEAM_MAX_BOIL = 3;

    /**
     * Vanilla freeze ticks after adding {@code add}: capped a little past the full-freeze mark so a
     * frozen creature keeps taking the vanilla freezing damage while it stays in the cold, but
     * thaws within a couple of seconds of leaving it.
     */
    public static int chill(int frozenTicks, int requiredToFreeze, int add) {
        int cap = Math.max(0, requiredToFreeze) + 40;
        long next = (long) Math.max(0, frozenTicks) + Math.max(0, add);
        return (int) Math.min(cap, next);
    }

    /** The mist's radius: the base, grown by the moon / emotion construct scale, bounded [1, 6]. */
    public static double mistRadius(float scale) {
        double s = Float.isFinite(scale) ? Math.max(1f, scale) : 1f;
        return Math.max(1.0, Math.min(6.0, MIST_RADIUS * s));
    }

    /**
     * The steam screen's radius from the water it boiled: real sources make real fog (2.5 for one,
     * +0.75 per extra source, at most 4.5), while pure condensation only makes a thin wisp (1.5).
     */
    public static double steamRadius(int boiled, float scale) {
        double s = Float.isFinite(scale) ? Math.max(1f, Math.min(2f, scale)) : 1f;
        double base = boiled <= 0 ? 1.5 : Math.min(4.5, 2.5 + 0.75 * (Math.min(boiled, STEAM_MAX_BOIL) - 1));
        return Math.min(6.0, base * s);
    }

    /** A wisp of steam lingers half as long as a boiled screen. */
    public static int steamTicks(int boiled) { return boiled <= 0 ? STEAM_TICKS / 2 : STEAM_TICKS; }

    /** Skin charges one condensation (shift, a press) wrings out of the air. */
    public static final int CONDENSE_CHARGES = 2;
}
