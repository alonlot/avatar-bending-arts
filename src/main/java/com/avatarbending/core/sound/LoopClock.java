package com.avatarbending.core.sound;

/**
 * The pure timing of one server-side sound loop (Plan 1E Task 12). Minecraft cannot loop a sound the server
 * sends, so {@code sound/LoopingSounds} plays the clip at once and plays it again every {@link #period()}
 * ticks (the clip length minus {@link #OVERLAP_TICKS}, so consecutive plays overlap slightly instead of
 * leaving a gap) for as long as the move that owns the loop lasts. No Minecraft types, so every rule is
 * unit-tested ({@code LoopClockTest}).
 *
 * <p>Rules: the start counts as the first emission (the caller plays it); {@link #tick} answers
 * {@link Action#EMIT} when a re-emit is due, {@link Action#EXPIRED} once the hard cap has passed (and
 * forever after), else {@link Action#NONE}; a stalled caller gets one late emit, never a burst of catch-ups;
 * the cap is clamped to [1, {@link #MAX_CAP_TICKS}] so no caller can ask for an unbounded loop. Mutable and
 * single-threaded (the server thread owns every loop).
 */
public final class LoopClock {

    /** What the driver should do on this tick. */
    public enum Action { NONE, EMIT, EXPIRED }

    /** A re-emit starts this many ticks before the previous play ends. */
    public static final int OVERLAP_TICKS = 3;
    /** Never re-emit more often than this, whatever the clip length. */
    public static final int MIN_PERIOD_TICKS = 4;
    /** The usual hard cap: 20 seconds. */
    public static final int DEFAULT_CAP_TICKS = 400;
    /** The most any caller may ask for. */
    public static final int MAX_CAP_TICKS = 400;

    private final int period;
    private final int cap;
    private long deadline;
    private long nextEmit;
    private int emissions = 1;

    /**
     * @param startTick the server tick the loop began (and was played once)
     * @param clipTicks the clip length in ticks (sets the period)
     * @param capTicks  the hard cap in ticks from the start, clamped to [1, {@link #MAX_CAP_TICKS}]
     */
    public LoopClock(long startTick, int clipTicks, int capTicks) {
        this.period = periodFor(clipTicks);
        this.cap = Math.max(1, Math.min(MAX_CAP_TICKS, capTicks));
        this.deadline = startTick + cap;
        this.nextEmit = startTick + period;
    }

    /** Ticks between emissions for a clip of {@code clipTicks}: length minus the overlap, never below the floor. */
    public static int periodFor(int clipTicks) {
        return Math.max(MIN_PERIOD_TICKS, clipTicks - OVERLAP_TICKS);
    }

    /** Advances to {@code now} (a server tick) and says what to do. */
    public Action tick(long now) {
        if (now >= deadline) return Action.EXPIRED;
        if (now < nextEmit) return Action.NONE;
        nextEmit = (now - nextEmit >= period) ? now + period : nextEmit + period;
        emissions++;
        return Action.EMIT;
    }

    /** The caller played the clip again right now (another loop of the same sound was stopped): count it and re-time. */
    public void restart(long now) {
        nextEmit = now + period;
        emissions++;
    }

    /** The owner is still going: the hard cap runs a full cap from {@code now}. */
    public void refresh(long now) {
        deadline = now + cap;
    }

    public int period() { return period; }

    /** The tick at (and after) which {@link #tick} reports {@link Action#EXPIRED}. */
    public long deadline() { return deadline; }

    /** How many times the clip has been played, the start included. */
    public int emissions() { return emissions; }
}
