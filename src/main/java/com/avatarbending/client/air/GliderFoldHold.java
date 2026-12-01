package com.avatarbending.client.air;

import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;

/**
 * Landing fold, client side: the server closes the glider the tick the player touches down, which
 * made the wings vanish in one frame. The `open` item property keeps answering "open" for a few
 * ticks after the stack's Open tag has dropped, so the wings stay up while the glide pose blends
 * out. Pure state, so it is unit-tested without a client.
 */
public final class GliderFoldHold {
    /** Ticks the open model is kept after the server closed the stack. */
    public static final int HOLD_TICKS = 4;

    private static final Int2LongOpenHashMap LAST_OPEN = new Int2LongOpenHashMap();

    private GliderFoldHold() {}

    /** @return whether the open model shows for entity {@code entityId} at {@code gameTime}. */
    public static synchronized boolean showsOpen(boolean tagOpen, int entityId, long gameTime) {
        return showsOpen(LAST_OPEN, tagOpen, entityId, gameTime);
    }

    static boolean showsOpen(Int2LongOpenHashMap seen, boolean tagOpen, int entityId, long gameTime) {
        if (tagOpen) {
            seen.put(entityId, gameTime);
            return true;
        }
        if (!seen.containsKey(entityId)) return false;
        long since = gameTime - seen.get(entityId);
        if (since >= 0 && since <= HOLD_TICKS) return true;
        seen.remove(entityId);
        return false;
    }

    /** Whether the fold hold still applies to {@code entityId} at {@code gameTime}; never records or removes anything. */
    public static synchronized boolean holding(int entityId, long gameTime) {
        return holding(LAST_OPEN, entityId, gameTime);
    }

    static boolean holding(Int2LongOpenHashMap seen, int entityId, long gameTime) {
        if (!seen.containsKey(entityId)) return false;
        long since = gameTime - seen.get(entityId);
        return since >= 0 && since <= HOLD_TICKS;
    }

    public static synchronized void clear() {
        LAST_OPEN.clear();
    }
}
