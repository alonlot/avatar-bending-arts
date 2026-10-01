package com.avatarbending.primitive;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * The client's record of which rendered players are mid-charge (Plan 1C Task 6): one {@link State}
 * per entity id, begun by WINDUP, ended by RELEASE / RECOVER / a cancelled hold, and dropped by
 * {@link #prune} once the entity is no longer loaded. Everything that lives "inside the charge
 * state" (the windup-to-loop hand-off, ruling P14's stoppable charge-loop cue) hangs off this, so
 * it can never outlive the charge. Pure: no Minecraft types, keyed by entity id.
 */
public final class ChargeTracker {

    /** One player's charge. Mutated only by the owning tracker's caller, on the client thread. */
    public static final class State {
        private final String abilityId;
        private boolean loopStarted;
        private int heldTicks;

        State(String abilityId) { this.abilityId = abilityId; }

        public String abilityId() { return abilityId; }

        /** True once the windup has been handed off to the charge loop (it happens only once). */
        public boolean loopStarted() { return loopStarted; }
        public void markLoopStarted() { loopStarted = true; }

        /** Client ticks since the windup began; drives the ember cue's build-up. */
        public int heldTicks() { return heldTicks; }
        public void tickHeld() { if (heldTicks < Integer.MAX_VALUE) heldTicks++; }
    }

    private final Map<Integer, State> states = new HashMap<>();

    /** Starts (or restarts: a fresh State, loop not yet started) a charge for this entity. */
    public State begin(int entityId, String abilityId) {
        State state = new State(abilityId);
        states.put(entityId, state);
        return state;
    }

    /** Ends this entity's charge. @return true if there was one */
    public boolean stop(int entityId) {
        return states.remove(entityId) != null;
    }

    /** The entity's charge, or null if it is not charging. */
    public State get(int entityId) {
        return states.get(entityId);
    }

    /**
     * Forgets every charge whose entity is not in {@code loadedIds} (despawned, out of range,
     * left the world). Without this a player who unloads mid-charge would leave a state behind
     * forever, and an id the server later reuses would inherit it.
     *
     * @return how many were dropped
     */
    public int prune(Collection<Integer> loadedIds) {
        Set<Integer> keep = loadedIds instanceof Set<Integer> set ? set : Set.copyOf(loadedIds);
        int before = states.size();
        states.keySet().retainAll(keep);
        return before - states.size();
    }

    public void clear() { states.clear(); }

    public int size() { return states.size(); }
}
