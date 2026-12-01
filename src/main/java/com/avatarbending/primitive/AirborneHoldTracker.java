package com.avatarbending.primitive;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Per rendered player, the state machine behind {@link AirborneHold}: ARMED when a release clip
 * with a registered hold starts, HOLDING once the release reached its hand-off tick with the
 * caster still airborne, and gone after the landing (or as soon as anything else takes over the
 * player's clip). A caster who has left the ground and comes back down BEFORE the hand-off (a
 * short flight, an air walk that bumps into something) lands at once too, instead of finishing
 * the release's in-air keys on the ground: the server ends those jets on landing as well. Pure: no Minecraft types, keyed by entity id; the client asks it once per tick
 * ({@code client/anim/PlayerAnimDriver}) and plays the clip it names.
 */
public final class AirborneHoldTracker {

    /** What the caller must do this tick. */
    public enum Action { NONE, START_HOLD, LAND }

    /**
     * Release ticks before a touchdown counts as an early landing (the server's own jets ignore the
     * ground for their first ticks too: flight after 3, air walk after a step period), so the
     * take-off tick, when the caster may still read as on the ground, never lands the clip.
     */
    public static final int MIN_TICKS_BEFORE_EARLY_LANDING = 6;

    private static final class Entry {
        final AirborneHold hold;
        boolean holding;
        boolean leftGround;
        int heldTicks;

        Entry(AirborneHold hold) { this.hold = hold; }
    }

    private final Map<Integer, Entry> entries = new HashMap<>();

    /**
     * A clip just started on this entity. A release clip with a hold ({@code hold} non-null) arms
     * it; the hold clip started by this tracker keeps it; any other clip (a new windup, another
     * cast, the landing) means something else owns the pose now, so the hold is forgotten.
     */
    public void clipStarted(int entityId, String clip, AirborneHold hold) {
        if (hold != null && hold.releaseClip().equals(clip)) {
            entries.put(entityId, new Entry(hold));
            return;
        }
        Entry e = entries.get(entityId);
        if (e != null && e.holding && e.hold.holdClip().equals(clip)) return;
        entries.remove(entityId);
    }

    /** The pose was cleared (recover to neutral, left the world): forget the hold. */
    public void stop(int entityId) {
        entries.remove(entityId);
    }

    /** The clip this entity should be playing right now for the hold to be alive, or null if none is tracked. */
    public String expectedClip(int entityId) {
        Entry e = entries.get(entityId);
        if (e == null) return null;
        return e.holding ? e.hold.holdClip() : e.hold.releaseClip();
    }

    /** The tracked hold of this entity, or null. */
    public AirborneHold holdOf(int entityId) {
        Entry e = entries.get(entityId);
        return e == null ? null : e.hold;
    }

    public boolean isHolding(int entityId) {
        Entry e = entries.get(entityId);
        return e != null && e.holding;
    }

    /**
     * One client tick for this entity.
     *
     * @param clipTick  the current tick of {@link #expectedClip} on the player, or -1 if that clip is
     *                  no longer what the player is playing (replaced or finished)
     * @param airborne  the player is off the ground and not in a liquid
     * @return {@link Action#START_HOLD} (play the hold clip now), {@link Action#LAND} (play the
     *         landing clip now) or {@link Action#NONE}
     */
    public Action tick(int entityId, int clipTick, boolean airborne) {
        Entry e = entries.get(entityId);
        if (e == null) return Action.NONE;
        if (clipTick < 0) { // something else took over the pose, or the release ran out
            entries.remove(entityId);
            return Action.NONE;
        }
        if (!e.holding) {
            if (airborne) e.leftGround = true;
            if (!airborne && e.leftGround && clipTick >= MIN_TICKS_BEFORE_EARLY_LANDING
                    && clipTick < e.hold.handoffTick()) { // came down before the hand-off
                entries.remove(entityId);
                return Action.LAND;
            }
            if (clipTick < e.hold.handoffTick()) return Action.NONE;
            if (!airborne) { // already down: the release's own recovery plays
                entries.remove(entityId);
                return Action.NONE;
            }
            e.holding = true;
            return Action.START_HOLD;
        }
        e.heldTicks++;
        if (!airborne || e.heldTicks >= e.hold.maxHoldTicks()) {
            entries.remove(entityId);
            return Action.LAND;
        }
        return Action.NONE;
    }

    /** Forgets every entity not in {@code loadedIds}. @return how many were dropped */
    public int prune(Set<Integer> loadedIds) {
        int before = entries.size();
        entries.keySet().retainAll(loadedIds);
        return before - entries.size();
    }

    public void clear() {
        entries.clear();
    }
}
