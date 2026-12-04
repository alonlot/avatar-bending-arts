package com.avatarbending.core.earth;

/**
 * Timed earth states a bender carries after casting (pure; behaviour lives in
 * {@code world.earth.EarthStatuses}). Every status the earth roster needs is declared here once
 * (Plan 3B Task 13), so a later ability adds its behaviour by registering it, never by editing
 * this list or a shared switch. Wire order: the ordinal is the bit in the status sync mask, so
 * only ever append.
 */
public enum EarthStatus {
    SEISMIC_SENSE, ROCK_SHOES, MAGNETIZATION, DUST_STEPPING, SUMMON_THE_STORM,
    EARTH_ARMOR, EARTH_TUNNELING, METEOR_FALL, METAL_ARMOR, LINE_SKATING,
    /** Mire: a bender who soft-landed in their own quicksand is let go by it for a moment (no behaviour, synced for the client's stuck check). */
    MIRE_FREED,
    /** Sand Spout's shift variant: carried over sand along the look, a plume thrown out behind (no gravity change; the pose is a client clip). */
    SAND_SAILING;

    /** This status's bit in a sync mask. */
    public int bit() {
        return 1 << ordinal();
    }

    /** True if {@code mask} carries this status. */
    public boolean in(int mask) {
        return (mask & bit()) != 0;
    }

    /** A mask with only the bits of declared statuses (a decoded mask is clamped through this). */
    public static int clampMask(int mask) {
        return mask & ((1 << values().length) - 1);
    }
}
