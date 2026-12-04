package com.avatarbending.core.water;

/**
 * Water next to a LARGE source (a lake, a bay, a waterfall's pool), pure. Round-2 show items 02 and 13
 * (and round-1 item 15): the charged water bullet runs a foam-crested ground wave that climbs steps, and the
 * water shield raises a toppling curtain that crashes forward onto its targets.
 *
 * <p>Ruling: the large-source threshold is {@link #MIN_SOURCES} (20, the round-2 curtain number; round 1 said 5).
 * The recorder's standard staged pool holds 12 sources, so every ordinary cast stays as it was; only a real lake
 * changes the move.
 */
public final class BigWaterRules {
    /** Water source blocks within reach that make a source "large". */
    public static final int MIN_SOURCES = 20;
    /** Horizontal reach of the count (the draw radius), and the vertical slice (down, up) of it. */
    public static final int SCAN_RADIUS = 8;
    public static final int SCAN_DOWN = 3;
    public static final int SCAN_UP = 2;

    // ---- the ground wave (item 02) -----------------------------------------------------------------
    /** A full-charge blast has this size ({@link WaterBulletRules#DRAWN_SIZE} x {@link WaterBulletRules#BLAST_SCALE}). */
    public static final float WAVE_REF_SIZE = WaterBulletRules.DRAWN_SIZE * WaterBulletRules.BLAST_SCALE;
    /** Wave body at the reference size: 2.5 wide, 1.2 tall, with a 0.25 block foam crest. */
    public static final float WAVE_WIDTH = 2.5f;
    public static final float WAVE_HEIGHT = 1.2f;
    public static final float WAVE_CREST = 0.25f;
    /** 6 blocks a second (0.3 a tick), up to 12 blocks: a visible 2 second run. */
    public static final double WAVE_SPEED = 0.3;
    public static final double WAVE_RANGE = 12.0;
    /** Fastest the wave's base climbs or drops per tick while following the floor (a step up per block of run). */
    public static final double CLIMB_PER_TICK = 0.34;
    public static final double DROP_PER_TICK = 0.5;
    /** A rise of more than this in one block of run is a wall: the wave breaks on it. */
    public static final double MAX_RISE = 1.01;
    /** Wave damage and shove at the reference size. */
    public static final float WAVE_DAMAGE = 5f;
    public static final float WAVE_KNOCKBACK = 1.5f;
    /** Upward lift of a swept target, so it is taken off its feet. */
    public static final double WAVE_LIFT = 0.42;

    // ---- the curtain (item 13) ---------------------------------------------------------------------
    public static final float CURTAIN_HEIGHT = 6f;
    public static final float CURTAIN_WIDTH = 5f;
    /** Ticks the wall takes to rise from the water. */
    public static final int RISE_TICKS = 12;
    /** A second cast inside this window topples the wall at once. */
    public static final int TOPPLE_WINDOW_TICKS = 60;
    /** Left standing, the wall topples by itself at this age (2.5 s). */
    public static final int STAND_TICKS = 50;
    public static final int TOPPLE_TICKS = 10;
    /** The collapsed water lies spreading this long before it is gone. */
    public static final int SPREAD_TICKS = 16;
    /** The crash covers 5 wide and 6 forward of the wall's foot, 3 blocks high. */
    public static final double CRASH_REACH = 6.0;
    public static final double CRASH_HALF_WIDTH = 2.5;
    public static final double CRASH_HEIGHT = 3.0;
    public static final float CRASH_DAMAGE = 7f;
    public static final float CRASH_KNOCKBACK = 1.7f;
    /** The 5 wide foam flood that runs on from the foot ({@link #waveWidth} of this size is 5). */
    public static final float FLOOD_SIZE = 2f * WAVE_REF_SIZE;
    /** Blocks the wall stands ahead of the bender. */
    public static final double CURTAIN_DISTANCE = 4.0;

    private BigWaterRules() {}

    /** Whether {@code sources} water source blocks in reach make a large source. */
    public static boolean isLarge(int sources) { return sources >= MIN_SOURCES; }

    /** Wave width (blocks) for a shot of {@code size}: 2.5 at a full-charge blast, 5 for the curtain's flood. */
    public static float waveWidth(float size) {
        float s = Float.isFinite(size) ? size : WAVE_REF_SIZE;
        return Math.max(1.5f, Math.min(6f, WAVE_WIDTH * s / WAVE_REF_SIZE));
    }

    /** Wave height (blocks): 1.2 at the reference, growing with the square root of the size, 0.8..1.8. */
    public static float waveHeight(float size) {
        float s = Float.isFinite(size) ? size : WAVE_REF_SIZE;
        return Math.max(0.8f, Math.min(1.8f, WAVE_HEIGHT * (float) Math.sqrt(s / WAVE_REF_SIZE)));
    }

    /**
     * The wave's base height after one tick over a floor of {@code ground}: it follows the floor but climbs at most
     * {@link #CLIMB_PER_TICK} and drops at most {@link #DROP_PER_TICK} (a step of rise per block of run).
     */
    public static double followHeight(double current, double ground) {
        if (!Double.isFinite(ground)) return current;
        double d = ground - current;
        return current + Math.max(-DROP_PER_TICK, Math.min(CLIMB_PER_TICK, d));
    }

    /** True when the floor ahead rises too steeply for the wave to climb: it breaks. */
    public static boolean blocked(double groundHere, double groundAhead) {
        return groundAhead - groundHere > MAX_RISE;
    }

    /** Ticks a wave of this range takes at its speed (about 40). */
    public static int waveTicks() { return (int) Math.ceil(WAVE_RANGE / WAVE_SPEED); }

    /** Fraction 0..1 of the wall risen {@code age} ticks after it was called up (smooth). */
    public static float rise(float age) {
        float t = Math.max(0f, Math.min(1f, age / RISE_TICKS));
        return t * t * (3f - 2f * t);
    }

    /** Lean (degrees, 0 upright, 90 flat) {@code t} ticks into the topple: it starts slowly and falls faster. */
    public static float lean(float t) {
        if (t <= 0) return 0f;
        float u = Math.min(1f, t / TOPPLE_TICKS);
        return 90f * u * u * (0.35f + 0.65f * u);
    }

    /** True when {@code (forward, lateral, up)} (blocks from the wall's foot, forward along its facing) is inside the crash zone. */
    public static boolean inCrashZone(double forward, double lateral, double up) {
        return forward >= -0.5 && forward <= CRASH_REACH && Math.abs(lateral) <= CRASH_HALF_WIDTH
                && up >= -0.5 && up <= CRASH_HEIGHT;
    }
}
