package com.avatarbending.core.water;

/**
 * The Foggy Swamp elder at the banyan-grove tree (water spec 2.2 and section 3; deviations D4,
 * D10, D11). Plantbending "becomes purchasable from the Foggy Swamp elder" after the full-moon
 * rite (ruling P-6); the price is sixteen emeralds (D11). Pure.
 */
public final class SwampElderRules {

    public static final int PRICE_EMERALDS = 16;

    public enum Verdict { SELL, NOT_WATER, BLOODBENDER, NEEDS_PHASE_CHANGE, ALREADY_KNOWN, NEEDS_EMERALDS }

    private SwampElderRules() {}

    /** Ruling C-8: the swamp tribe is a Water Tribe, and refuses a bloodbender like the North. */
    public static Verdict decide(boolean water, boolean bloodbender, boolean learnedPhaseChange,
                                 boolean learnedPlantbending, int emeraldsInHand) {
        if (!water) return Verdict.NOT_WATER;
        if (bloodbender) return Verdict.BLOODBENDER;
        if (learnedPlantbending) return Verdict.ALREADY_KNOWN;
        if (!learnedPhaseChange) return Verdict.NEEDS_PHASE_CHANGE;
        if (emeraldsInHand < PRICE_EMERALDS) return Verdict.NEEDS_EMERALDS;
        return Verdict.SELL;
    }
}
