package com.avatarbending.core.combat;

/**
 * What a bending hit does to the body it lands on (fight-feel SPEC 1.3). Pure.
 *
 * <p>Ordered by weight: a lighter reaction never replaces a heavier one that is still running.
 */
public enum HitReaction {
    /** A light hit: a short push back (0.5-1 block), interrupts a windup. */
    FLINCH(1),
    /** A medium hit, or a heavy hit on a guarding target: a slide of 1-3 blocks. */
    SKID(2),
    /** A heavy hit: launched, slides, lies down, gets up. */
    KNOCKDOWN(3),
    /** Held in place (ice, earth shackles, pinned): 60-120 ticks, then a break-out burst. */
    TRAP(4);

    private final int weight;

    HitReaction(int weight) { this.weight = weight; }

    public int weight() { return weight; }

    public boolean heavierThan(HitReaction other) { return weight > other.weight; }

    /** Wire id; the ordinal is stable because new kinds are only ever appended. */
    public static HitReaction byOrdinal(int ordinal) {
        HitReaction[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }
}
