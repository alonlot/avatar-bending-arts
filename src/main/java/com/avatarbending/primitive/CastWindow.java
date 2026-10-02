package com.avatarbending.primitive;

import java.util.HashMap;
import java.util.Map;

/**
 * Tracks which casters are currently INSIDE their cast - between the moment the server starts an
 * ability's {@code execute} and the moment it returns - so an effect can tell "emitted at the cast
 * moment" from "emitted later by an ability that kept its context" (milestone review m1). Only
 * the cast moment may send {@code castStart = true}: that flag restarts the caster's release
 * clip, cancels a fresh charge animation and holds the effect back by the strike delay, which
 * must never happen for a channelled ability's later pulses or a delayed detonation.
 *
 * <p>Pure (no Minecraft types), server-thread only. Re-entrant: a cast that triggers another
 * cast for the same caster stays open until BOTH have finished. Keys are compared with
 * {@code equals} (a {@code ServerPlayer} uses identity). An entry exists only while open, so
 * nothing leaks if the caster object is dropped.
 */
public final class CastWindow<K> {
    private final Map<K, Integer> depth = new HashMap<>();

    /** Marks {@code caster} as inside a cast. Pair every call with {@link #close} in a finally. */
    public void open(K caster) {
        depth.merge(caster, 1, Integer::sum);
    }

    /** Ends one open of {@code caster}; closing a caster that is not open is a no-op. */
    public void close(K caster) {
        depth.computeIfPresent(caster, (k, d) -> d > 1 ? d - 1 : null);
    }

    public boolean isOpen(K caster) {
        return depth.containsKey(caster);
    }
}
