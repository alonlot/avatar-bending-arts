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

    // The darts are the head of a swarm: visual-only daggers (no damage) gather round them.
    /** Visual-only daggers that fly with the three real darts. */
    public static final int SHARD_COUNT = 24;
    /** Length of one dagger (blocks). */
    public static final float SHARD_LENGTH = 0.35f;
    /** Flight speed of every dagger and dart: about 12 blocks a second. */
    public static final double SHARD_BLOCKS_PER_SECOND = 12.0;
    /** Ticks the daggers take to spread from the hands into the cloud. */
    public static final int SHARD_GATHER_TICKS = 6;
    /** Ticks the whole cloud hangs (counted from the launch, gather included) before the first release. */
    public static final int SHARD_HANG_TICKS = 16;
    /** The latest per-piece release offset, so the swarm leaves ragged, not as one volley. */
    public static final int SHARD_STAGGER_TICKS = 5;
    /** Cloud radius (blocks): the cloud is about 2.4 across. */
    public static final double CLOUD_RADIUS = 1.4;
    /** Cloud centre, blocks ahead of the hands, and its depth (+-). */
    public static final double CLOUD_AHEAD = 2.2;
    public static final double CLOUD_DEPTH = 0.9;

    /** Blocks per tick of a dagger's flight. */
    public static double shardBlocksPerTick() { return SHARD_BLOCKS_PER_SECOND / 20.0; }

    /**
     * Where dagger {@code index} hangs, relative to the hands, as {forward, right, up} blocks: a
     * golden-angle disc of {@link #CLOUD_RADIUS} round a point {@link #CLOUD_AHEAD} ahead, each piece at its
     * own depth. Pure and deterministic.
     */
    public static double[] shardSlot(int index) {
        int i = Math.max(0, index);
        double r = CLOUD_RADIUS * Math.sqrt((i % SHARD_COUNT + 0.5) / SHARD_COUNT);
        double a = i * 2.399963;
        double depth = ((i * 7) % 11 / 10.0 - 0.5) * 2.0 * CLOUD_DEPTH;
        return new double[] {CLOUD_AHEAD + depth, Math.cos(a) * r, Math.sin(a) * r};
    }

    /** Extra ticks before dagger {@code index} leaves the cloud (0..{@link #SHARD_STAGGER_TICKS}). */
    public static int shardStagger(int index) {
        return (Math.max(0, index) * 5) % (SHARD_STAGGER_TICKS + 1);
    }

    /** Ticks from the launch until dagger {@code index} is released. */
    public static int shardRelease(int index) { return SHARD_HANG_TICKS + shardStagger(index); }

    /** A small deterministic speed variation per dagger (0.9..1.1 of the base speed). */
    public static double shardSpeedScale(int index) { return 0.9 + 0.2 * (((Math.max(0, index) * 37) % 10) / 9.0); }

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
    public static final int MIST_TICKS = 60;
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

    // ---- the fog bank: steam next to a large water body (Katara hiding the harbour in fog)

    /** Water source blocks in reach that make a body big enough for a fog bank. */
    public static final int FOG_MIN_WATER = 5;
    /** The fog bank's widest radius (blocks). */
    public static final double FOG_MAX_RADIUS = 16.0;
    /** The small steam screen never gets wider than this; anything wider is a fog bank. */
    public static final double STEAM_MAX_RADIUS = 6.0;
    /** The fog stands about this tall (blocks), 3-8 in the show. */
    public static final double FOG_HEIGHT = 6.0;
    /** The fog lasts 30 seconds. */
    public static final int FOG_TICKS = 600;
    /** Ticks the fog takes to roll out to its full radius. */
    public static final int FOG_ROLL_TICKS = 36;
    /** The caster stays in view this long while the fog rolls out; only then does the fog hide them. */
    public static final int FOG_HIDE_DELAY_TICKS = 40;
    /** The dense fog's alpha (the small steam's is 0.45). */
    public static final float FOG_ALPHA = 0.8f;

    /** True when this many water sources in reach make a fog bank instead of a small steam screen. */
    public static boolean isFogBody(int waterBlocks) { return waterBlocks >= FOG_MIN_WATER; }

    /** True for a radius only a fog bank can have. */
    public static boolean isFogRadius(double radius) { return radius > STEAM_MAX_RADIUS; }

    /**
     * The fog bank's radius from the water in reach: 7 for a pool of five, +0.27 per further source, never past
     * {@link #FOG_MAX_RADIUS}; a bigger power scale (up to 2) widens it. Below {@link #FOG_MIN_WATER} sources this
     * is the ordinary {@link #steamRadius}.
     */
    public static double fogRadius(int waterBlocks, int boiled, float scale) {
        if (!isFogBody(waterBlocks)) return steamRadius(boiled, scale);
        double s = Float.isFinite(scale) ? Math.max(1f, Math.min(2f, scale)) : 1f;
        double base = 7.0 + 0.27 * (waterBlocks - FOG_MIN_WATER);
        return Math.min(FOG_MAX_RADIUS, Math.max(STEAM_MAX_RADIUS + 0.5, base * s));
    }

    /** How long the steam lasts: a fog bank hangs for {@link #FOG_TICKS}. */
    public static int steamTicks(int boiled, int waterBlocks) {
        return isFogBody(waterBlocks) ? FOG_TICKS : steamTicks(boiled);
    }

    /** Fraction (0..1) of its radius the fog has rolled out to {@code age} ticks after it was blown (ease-out). */
    public static double fogRoll(int age) {
        double t = Math.max(0.0, Math.min(1.0, age / (double) FOG_ROLL_TICKS));
        return 1.0 - (1.0 - t) * (1.0 - t);
    }

    /** Skin charges one condensation (shift, a press) wrings out of the air. */
    public static final int CONDENSE_CHARGES = 2;
}
