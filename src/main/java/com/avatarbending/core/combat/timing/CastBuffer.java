package com.avatarbending.core.combat.timing;

/**
 * Per-player cast lock and one-slot input buffer (spec 1.1). Pure: the caller supplies the tick.
 *
 * <p>After a cast {@link #fired fired} at tick {@code t}, the player is locked until the cancel tick
 * {@code t + timing.lockTicks()} (LIGHT: 5 ticks, HEAVY: windup + strike + hold, ULTIMATE: until its recovery
 * ends). A press while locked is {@link Result#DROPPED dropped}, except one in the last {@value #BUFFER_TICKS}
 * ticks before the cancel tick, which is {@link Result#QUEUED queued} (one slot, newest wins) and handed out by
 * {@link #pollDue} on the cancel tick. A press that finds the player free fires and discards the queue.
 *
 * @param <T> what a queued press carries (ability id and the charge measured at press time)
 */
public final class CastBuffer<T> {
    /** A press this many ticks (or fewer) before the cancel point is queued. */
    public static final int BUFFER_TICKS = 4;

    public enum Result { FIRE, QUEUED, DROPPED }

    private long cancelTick = Long.MIN_VALUE;
    private T queued;

    /** Whether the player is committed at {@code tick} (the cancel tick itself is free). */
    public boolean locked(long tick) {
        return tick < cancelTick;
    }

    /**
     * A press at {@code tick}. {@link Result#FIRE} means the caller should perform it now (and then call
     * {@link #fired}); QUEUED keeps {@code payload} in the single slot; DROPPED forgets it.
     */
    public Result press(long tick, T payload) {
        if (!locked(tick)) {
            queued = null;
            return Result.FIRE;
        }
        if (tick >= cancelTick - BUFFER_TICKS) {
            queued = payload;
            return Result.QUEUED;
        }
        return Result.DROPPED;
    }

    /** Records that a gated cast fired at {@code tick}: locks until {@code tick + timing.lockTicks()}. */
    public void fired(long tick, AttackTiming timing) {
        cancelTick = tick + timing.lockTicks();
    }

    /**
     * The queued press if the cancel tick has come, removing it from the slot; null otherwise. Call once per
     * tick; the caller performs the press and, if it fires, calls {@link #fired} again.
     */
    public T pollDue(long tick) {
        if (queued != null && !locked(tick)) {
            T out = queued;
            queued = null;
            return out;
        }
        return null;
    }

    public boolean hasQueued() {
        return queued != null;
    }

    /** Forgets the lock and the queue (death, logout, dimension change). */
    public void clear() {
        cancelTick = Long.MIN_VALUE;
        queued = null;
    }

    /** True when there is nothing to remember (so the owner can drop this buffer). */
    public boolean idle(long tick) {
        return queued == null && !locked(tick);
    }
}
