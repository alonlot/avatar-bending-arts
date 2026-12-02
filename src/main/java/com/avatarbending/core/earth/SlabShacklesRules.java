package com.avatarbending.core.earth;

/**
 * Pure numbers for earth spec ability 6, <b>Slab Shackles</b> (canon <i>rock cuff</i>,
 * <i>earth sinking</i>, <i>slab shackles</i>): how deep a hold sinks the target, how long each
 * binding holds, the timing the server and the clips share, and canon's precondition for the arm
 * slabs ("only lands on a target already rooted, downed or slowed"). No Minecraft types.
 */
public final class SlabShacklesRules {
    /** Rock cuffs hold this long at a plain release (scaled by the neutral-jing release). */
    public static final int CUFF_TICKS = 60;
    /** Earth sinking holds this long at a plain release. */
    public static final int SINK_TICKS = 120;
    /** Slab shackles hold this long at a plain release. */
    public static final int SHACKLE_TICKS = 100;
    /** No binding of this family outlasts this (EarthBindings caps at 600 as well). */
    public static final int MAX_TICKS = 400;
    /** Charge at which earth sinking closes the ground up round the chest instead of the waist. */
    public static final float DEEP_SINK_CHARGE = 0.8f;
    /** Height (blocks above the surface) the ground closes up round a sunken body: a hold, a deep hold. */
    public static final double CLOSE_HEIGHT = 0.38;
    public static final double DEEP_CLOSE_HEIGHT = 0.62;
    /** Ticks the target takes to sink one block: the progressive "forced down" of canon. */
    public static final int SINK_TICKS_PER_BLOCK = 10;
    /** The arm slabs rise out of the ground for this many ticks, then swing in. */
    public static final int SLAB_RISE_TICKS = 6;
    /** The arm slabs clap shut on this tick: the modifier clip's clap beat. */
    public static final int SLAB_CLAP_TICK = 11;
    /** A refused shackle's slabs rise, lean in, fall short and crumble within this many ticks. */
    public static final int SLAB_FAIL_TICKS = 16;
    /** The release clip's two-fist clap lands this many ticks (0.35 s) into the clip; the cast fires on it. */
    public static final int CUFF_CLAP_TICK = 7;
    /** The rock cuffs snap shut this many ticks after the cast: 0.3 s after the clap. */
    public static final int CUFF_SNAP_TICK = 6;

    private SlabShacklesRules() {}

    /**
     * Blocks earth sinking digs out from under the target: one past the hold threshold, none for a tap.
     * Ruling (recording 1): a two-deep pit buried a 2-block creature completely (unreadable, and not
     * canon: Fong sinks Katara to the neck); a deep hold instead closes the ground higher round the
     * body ({@link #closeHeight}) and holds longer ({@link #sinkTicks}).
     */
    public static int sinkDepth(float charge) {
        if (!Float.isFinite(charge) || charge < EarthRules.HOLD_THRESHOLD) return 0;
        return 1;
    }

    /** True for a deep hold: the ground closes up round the chest. */
    public static boolean deepSink(float charge) {
        return Float.isFinite(charge) && charge >= DEEP_SINK_CHARGE;
    }

    /** How high (blocks above the surface) the ground closes round the sunken body. */
    public static double closeHeight(float charge) {
        return deepSink(charge) ? DEEP_CLOSE_HEIGHT : CLOSE_HEIGHT;
    }

    /** Earth sinking's hold: {@link #SINK_TICKS}, half again for a deep hold, scaled by the release, capped. */
    public static int sinkTicks(float charge, float release) {
        int base = deepSink(charge) ? SINK_TICKS * 3 / 2 : SINK_TICKS;
        return bindTicks(base, release);
    }

    /** Ticks the whole sinking takes for {@code depth} blocks. */
    public static int sinkDuration(int depth) {
        return Math.max(0, depth) * SINK_TICKS_PER_BLOCK;
    }

    /**
     * How far (blocks) the target has been forced down {@code tick} ticks into a sinking of
     * {@code depth} blocks: eased in (the earth takes hold, then pulls), never past the depth.
     */
    public static double sunkAt(int tick, int depth) {
        int total = sinkDuration(depth);
        if (total <= 0 || tick <= 0) return 0.0;
        double t = Math.min(1.0, tick / (double) total);
        return depth * (t * t * (3.0 - 2.0 * t));
    }

    /** Binding length for {@code base} ticks at the neutral-jing {@code release}, capped. */
    public static int bindTicks(int base, float release) {
        return EarthRules.scaledTicks(base, release, MAX_TICKS);
    }

    /**
     * Canon: slab shackles "only land on a target already rooted, downed or slowed". Rooted = held
     * by any earth binding; downed = lying (sleeping / crawling on land); slowed = Slowness.
     */
    public static boolean shacklesLand(boolean bound, boolean slowed, boolean downed) {
        return bound || slowed || downed;
    }

    /**
     * The hold's charge feedback: the radius (blocks) of the ring of cracking ground closing in
     * around the target, from wide at the start of the hold to tight at a full charge.
     */
    public static double gripRadius(float charge) {
        float c = Float.isFinite(charge) ? Math.max(0f, Math.min(1f, charge)) : 0f;
        return 1.6 - 1.0 * c;
    }
}
