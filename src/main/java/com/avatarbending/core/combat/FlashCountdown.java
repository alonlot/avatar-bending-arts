package com.avatarbending.core.combat;

import java.util.HashMap;
import java.util.Map;

/**
 * Per-body white-flash timer counted in client ticks, independent of the level's game time (which
 * the server's time sync can move). A flash started during a tick lasts its full number of ticks:
 * the tick that is already running when it starts does not count. Pure; client thread only.
 */
public final class FlashCountdown {
    private static final class Entry {
        int left;
        boolean fresh = true;
        boolean rendered;
    }

    private final Map<Integer, Entry> entries = new HashMap<>();

    /** Starts (or extends to at least {@code ticks}) the flash of a body. */
    public void start(int id, int ticks) {
        if (ticks <= 0) return;
        Entry e = entries.get(id);
        if (e == null) {
            e = new Entry();
            entries.put(id, e);
        }
        if (ticks > e.left) e.left = ticks;
        e.fresh = true;
    }

    /** Whether the body is white right now. */
    public boolean active(int id) {
        Entry e = entries.get(id);
        return e != null && e.left > 0;
    }

    /** True once per flash, the first time it is asked while the flash is active (for the render log line). */
    public boolean firstRender(int id) {
        Entry e = entries.get(id);
        if (e == null || e.left <= 0 || e.rendered) return false;
        e.rendered = true;
        return true;
    }

    /** End of one client tick. */
    public void tick() {
        entries.values().removeIf(e -> {
            if (e.fresh) {
                e.fresh = false;
                return false;
            }
            return --e.left <= 0;
        });
    }

    public boolean isEmpty() { return entries.isEmpty(); }

    public void clear() { entries.clear(); }
}
