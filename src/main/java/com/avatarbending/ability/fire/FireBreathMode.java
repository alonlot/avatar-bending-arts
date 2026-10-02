package com.avatarbending.ability.fire;

/**
 * The three things one {@code FireBreathConstruct} can be (Fire spec ability 11): the mouth
 * {@link #CONE} (L), the {@link #WALL} of fiery breath (R) and the {@link #SMOKE}screen (shift).
 * Pure: the per-mode numbers come from {@link FireBreathCurve}. The save-data form is the
 * constant's {@link #name()}.
 */
public enum FireBreathMode {
    CONE(FireBreathCurve.CONE_LIFE_TICKS, FireBreathCurve.CONE_LENGTH, true, FireBreathCurve.CONE_BLOCK_CAP),
    WALL(FireBreathCurve.WALL_LIFE_TICKS, FireBreathCurve.WALL_LENGTH, false, FireBreathCurve.WALL_BLOCK_CAP),
    /** No flame at all: no damage, no ignition, no fire; only the cloud's real effects
     *  (mobs after the caster lose them, players the caster may harm are blinded once). */
    SMOKE(FireBreathCurve.SMOKE_LIFE_TICKS, 0.0, false, 0);

    private final int lifeTicks;
    private final double length;
    private final boolean followsHead;
    private final int blockCap;

    FireBreathMode(int lifeTicks, double length, boolean followsHead, int blockCap) {
        this.lifeTicks = lifeTicks;
        this.length = length;
        this.followsHead = followsHead;
        this.blockCap = blockCap;
    }

    /** Ticks the breath lasts. */
    public int lifeTicks() { return lifeTicks; }

    /** Full length of the flame in blocks (0 for the smokescreen, which has no flame). */
    public double length() { return length; }

    /** Whether the breath keeps pointing where the caster looks (the cone) or stays where it was
     *  breathed (the wall and the cloud). */
    public boolean followsHead() { return followsHead; }

    /** Most blocks one breath may try to light (0 = none). */
    public int blockCap() { return blockCap; }

    /** Whether this mode hurts anything: every mode except the smokescreen. */
    public boolean damages() { return this != SMOKE; }

    /** The mode saved as {@code name}, or null if it is not one of ours (a corrupt save). */
    public static FireBreathMode byName(String name) {
        for (FireBreathMode m : values()) if (m.name().equals(name)) return m;
        return null;
    }
}
