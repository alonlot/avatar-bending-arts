package com.avatarbending.primitive;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Tracks which targets a single persisting construct (a whip, a wall, a ring) has already
 * damaged, so a construct that lives for several ticks hits each target once rather than every
 * tick it overlaps them. Pure logic: no Minecraft types, so it is unit testable.
 */
public final class HitTracker {
    private final Set<UUID> hit = new HashSet<>();

    /** True the first time this id is seen; false on every later call for the same id. */
    public boolean tryHit(UUID id) {
        return hit.add(id);
    }

    public void reset() { hit.clear(); }

    public int count() { return hit.size(); }
}
