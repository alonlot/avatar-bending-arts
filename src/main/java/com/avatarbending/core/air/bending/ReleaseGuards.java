package com.avatarbending.core.air.bending;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * One player's channel release guards (ruling R4B-CHANNEL, drift E7). The engine casts on key-up,
 * so the press that ENDS a channel is followed by a release that would start it again. When a
 * re-press ends a channel, its family is guarded: the next cast attempt of that family is refused
 * silently and consumes the guard. The guard lasts {@code ticks} after it was armed, and is kept up
 * for as long as the very press that ended the channel is still held ({@link #hold}), so a long
 * hold cannot outlast it. Server ticks are plain ints (the server's tick count). Pure, not thread-safe.
 */
public final class ReleaseGuards {
    private static final class Guard {
        final int stampTick;
        int until;

        Guard(int stampTick, int until) {
            this.stampTick = stampTick;
            this.until = until;
        }
    }

    private final Map<String, Guard> guards = new HashMap<>();

    /** Guards {@code family} for {@code ticks} from {@code now}; {@code stampTick} names the press that ended the channel. */
    public void arm(String family, int stampTick, int now, int ticks) {
        if (family == null || ticks <= 0) return;
        guards.put(family, new Guard(stampTick, now + ticks));
    }

    /**
     * The player is holding a press of {@code chargingFamily} stamped at {@code stampTick}: if that is
     * the press that armed the family's guard, the guard is pushed to {@code now + ticks}.
     */
    public void hold(String chargingFamily, int stampTick, int now, int ticks) {
        if (chargingFamily == null) return;
        Guard g = guards.get(chargingFamily);
        if (g != null && g.stampTick == stampTick) g.until = Math.max(g.until, now + ticks);
    }

    /** True while {@code family} is guarded at {@code now}. An expired guard is dropped. */
    public boolean active(String family, int now) {
        if (family == null) return false;
        Guard g = guards.get(family);
        if (g == null) return false;
        if (now >= g.until) {
            guards.remove(family);
            return false;
        }
        return true;
    }

    /** The cast attempt the guard exists for: true (refuse it) and the guard is gone. */
    public boolean consume(String family, int now) {
        if (!active(family, now)) return false;
        guards.remove(family);
        return true;
    }

    /** Drops every expired guard. */
    public void prune(int now) {
        for (Iterator<Guard> it = guards.values().iterator(); it.hasNext(); ) {
            if (now >= it.next().until) it.remove();
        }
    }

    public boolean isEmpty() { return guards.isEmpty(); }

    public void clear() { guards.clear(); }
}
