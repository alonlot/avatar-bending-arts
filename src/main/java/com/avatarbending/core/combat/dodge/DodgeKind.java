package com.avatarbending.core.combat.dodge;

/** The visible dodges (fight-feel SPEC 1.6). Pure. The wire id is the ordinal: append only. */
public enum DodgeKind {
    SIDESTEP_LEFT("dodge_sidestep_left", false),
    SIDESTEP_RIGHT("dodge_sidestep_right", false),
    BACKSTEP("dodge_backstep", false),
    AIR_BACKFLIP("dodge_air_backflip", true),
    AIR_LEAP("dodge_air_leap", true);

    private final String clip;
    private final boolean air;

    DodgeKind(String clip, boolean air) {
        this.clip = clip;
        this.air = air;
    }

    /** Name of the player-animation clip of this dodge. */
    public String clip() { return clip; }

    /** True for the air-bender-only moves (back-flip, leap). */
    public boolean isAir() { return air; }

    public boolean isSidestep() { return this == SIDESTEP_LEFT || this == SIDESTEP_RIGHT; }

    public static DodgeKind byOrdinal(int ordinal) {
        DodgeKind[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : null;
    }
}
