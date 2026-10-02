package com.avatarbending.core;

/**
 * Rate limit for the "why did my cast not work" action-bar message: at most one per
 * {@link #MIN_INTERVAL_TICKS} server ticks per player, so holding or mashing the key never spams.
 * Pure, one instance per player (held, transient, by {@link BenderState}).
 */
public final class RefusalThrottle {
    public static final int MIN_INTERVAL_TICKS = 10;

    private long lastTick = Long.MIN_VALUE;
    private boolean any;

    /** True (and records {@code nowTick}) when a message may be shown now; false when throttled. */
    public boolean tryAcquire(long nowTick) {
        // nowTick < lastTick means the clock restarted (new server run): treat as long ago.
        if (any && nowTick >= lastTick && nowTick - lastTick < MIN_INTERVAL_TICKS) return false;
        lastTick = nowTick;
        any = true;
        return true;
    }

    /** Whether a message has ever been let through (test and debugging aid). */
    public boolean hasAcquired() { return any; }
}
