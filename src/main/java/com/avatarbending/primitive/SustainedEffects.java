package com.avatarbending.primitive;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.IntPredicate;

/**
 * Pure bookkeeping for sustained (start/update/stop) effects on the client - Plan 1B amendment F,
 * built in Plan 1D task F4. Maps a server-allocated handle id to a payload (the client's live
 * effect object) and decides, once per client tick, which effects must end. No Minecraft types:
 * entity presence is injected as an {@link IntPredicate} so every rule is unit-testable.
 *
 * <p>An effect ends when any of these happens - so a lost STOP packet can never leave an eternal
 * effect:
 * <ul>
 *   <li>{@link #remove} (a STOP packet);</li>
 *   <li><b>lease expiry:</b> no START/UPDATE ({@link #put}/{@link #touch}) for more than
 *       {@link #IDLE_TIMEOUT_TICKS} client ticks (10 s). The server must renew a long-lived
 *       effect by calling {@code VfxHandle.update} at least that often;</li>
 *   <li><b>anchor gone:</b> an anchored effect whose anchor entity was present and is now absent
 *       ends that same tick. An anchor never seen at all gets {@link #ANCHOR_GRACE_TICKS} ticks
 *       of grace (its spawn packet may still be in flight), then the effect ends;</li>
 *   <li>{@link #clear} (level change / logout).</li>
 * </ul>
 * The map is bounded by {@link #MAX_ACTIVE}: a hostile or buggy server cannot grow it forever.
 */
public final class SustainedEffects<T> {

    /** Anchor id meaning "world space, not attached to an entity". Entity ids are positive. */
    public static final int NO_ANCHOR = -1;
    /** 10 seconds without a START/UPDATE and the effect is dropped. */
    public static final int IDLE_TIMEOUT_TICKS = 200;
    /** Half a second for an anchor entity's spawn packet to arrive. */
    public static final int ANCHOR_GRACE_TICKS = 10;
    /** Live sustained effects per client; far above what twelve abilities x a server need. */
    public static final int MAX_ACTIVE = 256;

    private static final class Entry<T> {
        final T payload;
        int anchorId;
        int idleTicks;
        boolean anchorSeen;
        int anchorMissingTicks;

        Entry(T payload, int anchorId) {
            this.payload = payload;
            this.anchorId = anchorId;
        }
    }

    private final Map<Integer, Entry<T>> entries = new LinkedHashMap<>();

    /** @return the live payload for {@code id}, or null. */
    public T get(int id) {
        Entry<T> e = entries.get(id);
        return e == null ? null : e.payload;
    }

    /** @return the anchor id of a live effect, or {@link #NO_ANCHOR} if none/unknown. */
    public int anchorOf(int id) {
        Entry<T> e = entries.get(id);
        return e == null ? NO_ANCHOR : e.anchorId;
    }

    /**
     * Adds (or replaces) an effect with a fresh lease. Adding a NEW id when {@link #MAX_ACTIVE}
     * effects are live is refused; the caller must then discard {@code payload} itself.
     *
     * @return false only when refused by the cap.
     */
    public boolean put(int id, int anchorId, T payload) {
        if (!entries.containsKey(id) && entries.size() >= MAX_ACTIVE) return false;
        entries.put(id, new Entry<>(payload, anchorId));
        return true;
    }

    /**
     * Renews an effect's lease (an UPDATE packet) and (re)sets its anchor; a changed anchor
     * restarts the anchor grace period.
     *
     * @return false if no such effect is live.
     */
    public boolean touch(int id, int anchorId) {
        Entry<T> e = entries.get(id);
        if (e == null) return false;
        e.idleTicks = 0;
        if (e.anchorId != anchorId) {
            e.anchorId = anchorId;
            e.anchorSeen = false;
            e.anchorMissingTicks = 0;
        }
        return true;
    }

    /** Stops an effect. @return its payload, or null if it was not live (duplicate STOP). */
    public T remove(int id) {
        Entry<T> e = entries.remove(id);
        return e == null ? null : e.payload;
    }

    /**
     * Advances every effect by one client tick and ends the ones whose lease ran out or whose
     * anchor is gone, handing each ended payload to {@code onEnded}.
     */
    public void tick(IntPredicate anchorPresent, Consumer<T> onEnded) {
        Iterator<Entry<T>> it = entries.values().iterator();
        while (it.hasNext()) {
            Entry<T> e = it.next();
            boolean end = ++e.idleTicks > IDLE_TIMEOUT_TICKS;
            if (!end && e.anchorId != NO_ANCHOR) {
                if (anchorPresent.test(e.anchorId)) {
                    e.anchorSeen = true;
                    e.anchorMissingTicks = 0;
                } else if (e.anchorSeen) {
                    end = true;
                } else {
                    end = ++e.anchorMissingTicks > ANCHOR_GRACE_TICKS;
                }
            }
            if (end) {
                it.remove();
                onEnded.accept(e.payload);
            }
        }
    }

    /** Visits every live payload in insertion order. Must not add/remove during the visit. */
    public void forEach(Consumer<T> visitor) {
        for (Entry<T> e : entries.values()) visitor.accept(e.payload);
    }

    /** Ends everything (level change / logout), handing each payload to {@code onRemoved}. */
    public void clear(Consumer<T> onRemoved) {
        for (Entry<T> e : entries.values()) onRemoved.accept(e.payload);
        entries.clear();
    }

    public int size() {
        return entries.size();
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }
}
