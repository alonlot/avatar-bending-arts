package com.avatarbending.core.earth;

/** Pure expiry arithmetic for earth writing pebbles. */
public final class PebbleLifetime {
    /** A piece never lives longer than this past its stamp, so a corrupt expiry cannot keep it for ever. */
    public static final long MAX_TICKS = 1200L;

    private PebbleLifetime() {}

    /** Ticks left before {@code expiresAt}; 0 or less means it is due. A stamp absurdly far ahead counts as expired. */
    public static long remaining(long expiresAt, long now) {
        long left = expiresAt - now;
        return left > MAX_TICKS ? 0 : left;
    }

    public static boolean expired(long expiresAt, long now) {
        return remaining(expiresAt, now) <= 0;
    }
}
