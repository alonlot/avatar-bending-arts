package com.avatarbending.core.combat;

/**
 * The phases of one reaction, advanced once per server tick (SPEC 1.3). Pure.
 *
 * <ul>
 *   <li>FLINCH 18 ticks; SKID 15 ticks.</li>
 *   <li>KNOCKDOWN: AIRBORNE until landed (at least 7, at most 20 ticks), SLIDE 11, DOWN
 *       {@code downTicks} (24-60), GETUP 10.</li>
 *   <li>TRAP: TRAPPED 60-120 ticks, then BREAKOUT 12 ticks (the white burst; the body is free).</li>
 * </ul>
 */
public final class ReactionTimeline {
    public static final int FLINCH_TICKS = 18;
    public static final int SKID_TICKS = 15;
    public static final int AIRBORNE_MIN = 7;
    public static final int AIRBORNE_MAX = 20;
    public static final int SLIDE_TICKS = 11;
    public static final int DOWN_MIN = 24;
    public static final int DOWN_MAX = 60;
    public static final int DOWN_DEFAULT = 40;
    public static final int GETUP_TICKS = 10;
    public static final int TRAP_MIN = 60;
    public static final int TRAP_MAX = 120;
    public static final int BREAKOUT_TICKS = 12;

    private final HitReaction kind;
    private final int downTicks;
    private final int trapTicks;
    private ReactionPhase phase;
    private int elapsed;

    private ReactionTimeline(HitReaction kind, ReactionPhase first, int downTicks, int trapTicks) {
        this.kind = kind;
        this.phase = first;
        this.downTicks = downTicks;
        this.trapTicks = trapTicks;
    }

    /** @param downTicks clamped to 24-60; @param trapTicks clamped to 60-120 */
    public static ReactionTimeline start(HitReaction kind, int downTicks, int trapTicks) {
        ReactionPhase first = switch (kind) {
            case FLINCH -> ReactionPhase.FLINCH;
            case SKID -> ReactionPhase.SKID;
            case KNOCKDOWN -> ReactionPhase.AIRBORNE;
            case TRAP -> ReactionPhase.TRAPPED;
        };
        return new ReactionTimeline(kind, first, clamp(downTicks, DOWN_MIN, DOWN_MAX), clamp(trapTicks, TRAP_MIN, TRAP_MAX));
    }

    public static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }

    public HitReaction kind() { return kind; }

    public ReactionPhase phase() { return phase; }

    /** Ticks spent in the current phase. */
    public int elapsed() { return elapsed; }

    public boolean finished() { return phase == ReactionPhase.NONE; }

    /** Length of the current phase; for AIRBORNE the cap (the real end is the landing). */
    public int phaseLength() { return lengthOf(phase); }

    private int lengthOf(ReactionPhase p) {
        return switch (p) {
            case FLINCH -> FLINCH_TICKS;
            case SKID -> SKID_TICKS;
            case AIRBORNE -> AIRBORNE_MAX;
            case SLIDE -> SLIDE_TICKS;
            case DOWN -> downTicks;
            case GETUP -> GETUP_TICKS;
            case TRAPPED -> trapTicks;
            case BREAKOUT -> BREAKOUT_TICKS;
            case NONE -> 0;
        };
    }

    /**
     * Advances one tick.
     *
     * @param onGround whether the body stands on the ground now (ends AIRBORNE once 7 ticks passed)
     * @return true when the phase changed
     */
    public boolean tick(boolean onGround) {
        if (phase == ReactionPhase.NONE) return false;
        elapsed++;
        boolean done;
        if (phase == ReactionPhase.AIRBORNE) done = elapsed >= AIRBORNE_MAX || (onGround && elapsed >= AIRBORNE_MIN);
        else done = elapsed >= lengthOf(phase);
        if (!done) return false;
        phase = next(phase);
        elapsed = 0;
        return true;
    }

    /** Ends a running TRAPPED phase now: the body goes straight to the BREAKOUT burst. False in any other phase. */
    public boolean endTrap() {
        if (phase != ReactionPhase.TRAPPED) return false;
        phase = ReactionPhase.BREAKOUT;
        elapsed = 0;
        return true;
    }

    private ReactionPhase next(ReactionPhase p) {
        return switch (p) {
            case FLINCH, SKID, GETUP, BREAKOUT, NONE -> ReactionPhase.NONE;
            case AIRBORNE -> ReactionPhase.SLIDE;
            case SLIDE -> ReactionPhase.DOWN;
            case DOWN -> ReactionPhase.GETUP;
            case TRAPPED -> ReactionPhase.BREAKOUT;
        };
    }
}
