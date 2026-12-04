package com.avatarbending.core.combat;

/** The stage a reacting body is in. Pure. */
public enum ReactionPhase {
    NONE(false),
    FLINCH(false),
    SKID(false),
    /** Knockdown: thrown through the air. */
    AIRBORNE(true),
    /** Knockdown: sliding along the ground with dust. */
    SLIDE(true),
    /** Knockdown: lying still (server config downTicks). */
    DOWN(true),
    /** Knockdown: the short get-up. */
    GETUP(true),
    /** Held in place. */
    TRAPPED(true),
    /** The 12-tick white burst after a trap breaks; the body is free already. */
    BREAKOUT(false);

    private final boolean incapacitated;

    ReactionPhase(boolean incapacitated) { this.incapacitated = incapacitated; }

    /** No casting, slowed movement. */
    public boolean incapacitated() { return incapacitated; }

    public static ReactionPhase byOrdinal(int ordinal) {
        ReactionPhase[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : NONE;
    }
}
