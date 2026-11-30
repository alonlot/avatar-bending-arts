package com.avatarbending.core.air.bending;

/** Concussive Wake: "charge scales with laps" (spec 15). CONSTANT: 3 laps is full; 0 laps still makes a weak wake. Pure. */
public final class WakePower {
    public static final int FULL_LAPS = 3;
    public static final float STANDING = 0.15f;

    private WakePower() {}

    public static float of(int laps) {
        int l = Math.max(0, Math.min(FULL_LAPS, laps));
        return STANDING + (1f - STANDING) * l / FULL_LAPS;
    }
}
