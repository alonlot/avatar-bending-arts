package com.avatarbending.core.combat.dodge;

import java.util.EnumMap;
import java.util.Map;

/**
 * Finds a double tap on a key from one polled sample per tick. Only a fresh press (the key was up on
 * the previous sample) counts, so a held key and keyboard repeats never fire; two presses at most
 * {@code window} ticks apart are a double tap, after which the tap is spent (a third quick press
 * starts a new pair). Pure: the caller supplies the tick.
 */
public final class DoubleTapDetector {
    public static final int WINDOW_MIN = 2;
    public static final int WINDOW_MAX = 12;
    public static final int WINDOW_DEFAULT = 6;

    /** The keys that can be double-tapped. */
    public enum Key { LEFT, RIGHT, BACK, JUMP }

    private static final long NONE = Long.MIN_VALUE;

    private final Map<Key, Boolean> down = new EnumMap<>(Key.class);
    private final Map<Key, Long> lastPress = new EnumMap<>(Key.class);

    public static int clampWindow(int window) { return Math.max(WINDOW_MIN, Math.min(WINDOW_MAX, window)); }

    /**
     * Feeds the state of {@code key} for tick {@code tick}.
     *
     * @return true exactly on the press that completes a double tap
     */
    public boolean update(Key key, boolean isDown, long tick, int window) {
        boolean was = down.getOrDefault(key, false);
        down.put(key, isDown);
        if (!isDown || was) return false;
        long last = lastPress.getOrDefault(key, NONE);
        if (last != NONE && tick >= last && tick - last <= clampWindow(window)) {
            lastPress.put(key, NONE);
            return true;
        }
        lastPress.put(key, tick);
        return false;
    }

    /** Forgets every key (a screen opened, the player left the world). */
    public void reset() {
        down.clear();
        lastPress.clear();
    }
}
