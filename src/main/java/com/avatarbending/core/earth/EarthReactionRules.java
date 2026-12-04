package com.avatarbending.core.earth;

import com.avatarbending.core.combat.HitReaction;

/**
 * Which hit reaction (fight-feel SPEC 1.3) an earth hit gives. Pure. Earth no longer pushes bodies with raw
 * knockback: a thrown rock, a column, a slab or a stomp names a reaction and {@code HitReactions} moves the body.
 *
 * <p>Classes: a chip or a seam cell is a flinch; a thrown rock, a kick, a gauntlet straight or a slid plate is a
 * skid (medium); a compressed boulder, a column launch, a bomb, a stomp plate and a two-gauntlet blow knock down.
 */
public final class EarthReactionRules {
    private EarthReactionRules() {}

    /** A knock strength this large or larger is a knockdown. */
    public static final double KNOCKDOWN_FROM = 1.0;
    /** A knock strength this large or larger (and below {@link #KNOCKDOWN_FROM}) is a skid. */
    public static final double SKID_FROM = 0.5;

    /**
     * The reaction of a hit given a legacy knock strength: 1.0 and up knocks down, 0.5 and up skids, any push
     * below that flinches, no push (0) returns null so the central damage rule picks.
     */
    public static HitReaction forKnock(double knock) {
        if (knock >= KNOCKDOWN_FROM) return HitReaction.KNOCKDOWN;
        if (knock >= SKID_FROM) return HitReaction.SKID;
        return knock > 0.0 ? HitReaction.FLINCH : null;
    }

    /** An explicit reaction wins over the one derived from the knock strength. */
    public static HitReaction choose(HitReaction explicit, double knock) {
        return explicit != null ? explicit : forKnock(knock);
    }

    /** The column: a launch off a floor column knocks down, a ram from a wall column skids, a seam cell flinches. */
    public static HitReaction column(boolean floorColumn) {
        return floorColumn ? HitReaction.KNOCKDOWN : HitReaction.SKID;
    }

    /** The earth gauntlet: one gauntlet skids, both knock down. */
    public static HitReaction gauntlet(boolean both) {
        return both ? HitReaction.KNOCKDOWN : HitReaction.SKID;
    }
}
