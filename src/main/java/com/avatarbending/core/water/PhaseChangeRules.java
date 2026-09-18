package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;

/**
 * Deviation D1: freezing a held or thrown mass (R, "the phase-change rule") is available from
 * Novice, scaled so the Novice freeze is small, slow to set, brittle and short-lived. Phase Change
 * (#13, "the mark of a master waterbender") makes it instant and lets the bender counter-phase an
 * enemy's construct. Pure.
 */
public final class PhaseChangeRules {
    /**
     * @param setTicks      ticks between pressing R and the mass being solid
     * @param lifetimeTicks how long a frozen construct lasts before it breaks up
     * @param brittleness   fraction of durability lost per hit (1.0 = shatters on the first hit)
     */
    public record Freeze(int setTicks, int lifetimeTicks, float brittleness) {}

    public static final Freeze NOVICE_FREEZE = new Freeze(20, 600, 1.0f);
    public static final Freeze ADEPT_FREEZE = new Freeze(10, 1200, 0.6f);
    public static final Freeze MASTER_FREEZE = new Freeze(5, 2400, 0.3f);
    public static final Freeze PHASE_CHANGE_FREEZE = new Freeze(0, 6000, 0.1f);

    private PhaseChangeRules() {}

    public static Freeze freezeFor(MasteryTier tier, boolean phaseChangeLearned) {
        if (phaseChangeLearned) return PHASE_CHANGE_FREEZE;
        if (tier == null) return NOVICE_FREEZE;
        return switch (tier) {
            case NOVICE -> NOVICE_FREEZE;
            case ADEPT -> ADEPT_FREEZE;
            case MASTER -> MASTER_FREEZE;
        };
    }

    /** Pakku's counter: seizing an enemy's water and changing its state is Phase Change only. */
    public static boolean canCounterPhase(boolean phaseChangeLearned) {
        return phaseChangeLearned;
    }
}
