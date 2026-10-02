package com.avatarbending.core.fire;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Per-performer de-duplication of Dancing Dragon pad fires, with no Minecraft types so it is unit-testable.
 *
 * <p>A pad's entity-inside callback runs every tick a player overlaps it, so one pad must report a step to the
 * trial once per ENTRY, not once per tick. The pad's own {@code POWERED} state used to be that gate, but it is
 * shared: with two performers on one pad the second was ignored, and progress is per performer (Ruling R16).
 * This keys the gate by player instead: a player re-fires the same pad only {@code windowTicks} after their own
 * last fire there (the pad's reset period, so a performer who keeps standing on a pad re-fires, and the
 * trial's Ruling R4 absorbs the repeat of the last step), and stepping on a different pad always fires. Another
 * player's fire never blocks this one.
 *
 * <p>Bounded: one entry per player (a new fire replaces the old), {@link #MAX_ENTRIES} at most; on logout the
 * caller {@link #forget forgets} the player, and when the table is full expired entries are pruned first and, if it
 * is still full, it is cleared (the cost is one extra re-fire, which R4 absorbs). Server thread only.
 */
public final class PadStepDedupe {
    /** Most players remembered at once. */
    public static final int MAX_ENTRIES = 512;

    private record Fire(long pos, long tick) {}

    private final int windowTicks;
    private final Map<UUID, Fire> last = new HashMap<>();

    public PadStepDedupe(int windowTicks) {
        this.windowTicks = Math.max(1, windowTicks);
    }

    /**
     * Records {@code player} on the pad at packed position {@code pos} at game tick {@code now} and says whether
     * to report the step: false only when this same player fired this same pad less than the window ago.
     */
    public boolean tryFire(UUID player, long pos, long now) {
        Fire previous = last.get(player);
        if (previous != null && previous.pos() == pos) {
            long age = now - previous.tick();
            if (age >= 0 && age < windowTicks) return false;
        }
        if (previous == null && last.size() >= MAX_ENTRIES) {
            prune(now);
            if (last.size() >= MAX_ENTRIES) last.clear();
        }
        last.put(player, new Fire(pos, now));
        return true;
    }

    /** Forgets {@code player} (logout). */
    public void forget(UUID player) {
        last.remove(player);
    }

    /** Drops every entry older than the window (or from the future: a world whose clock went back). */
    public void prune(long now) {
        for (Iterator<Fire> it = last.values().iterator(); it.hasNext(); ) {
            long age = now - it.next().tick();
            if (age < 0 || age >= windowTicks) it.remove();
        }
    }

    public void clear() {
        last.clear();
    }

    public int size() {
        return last.size();
    }
}
