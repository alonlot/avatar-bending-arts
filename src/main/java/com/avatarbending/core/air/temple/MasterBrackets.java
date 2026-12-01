package com.avatarbending.core.air.temple;

import java.util.ArrayList;
import java.util.List;

/**
 * Spec 2 tier note: "the master NPC teaches Master abilities one at a time as the player clears
 * brackets of the thirty-six tiers". Ruling R-TIERS: one per 6 tiers. The air scooter comes first
 * because canon makes it the invention-path key (spec 4 stage 2). Ruling R-BRACKET-TIER covers
 * castability. Ruling R-SUFFOCATE: Yangchen's technique is taught only to the anointed. Pure.
 */
public final class MasterBrackets {
    public static final int BRACKET_SIZE = 6;
    public static final List<String> ORDER = List.of(
            "avatarbending:air_scooter",
            "avatarbending:air_spout",
            "avatarbending:tornado",
            "avatarbending:air_blades",
            "avatarbending:concussive_wake",
            "avatarbending:spiritual_projection");
    public static final String YANGCHEN = "avatarbending:yangchen_suffocation";

    private MasterBrackets() {}

    public static List<String> earned(int cleared, boolean anointed) {
        List<String> out = new ArrayList<>();
        int brackets = anointed ? ORDER.size() : Math.min(ORDER.size(), Math.max(0, cleared) / BRACKET_SIZE);
        for (int i = 0; i < brackets; i++) out.add(ORDER.get(i));
        if (anointed) out.add(YANGCHEN);
        return out;
    }

    /** The tier count at which the next technique is taught, or -1 when all six are earned. */
    public static int nextThreshold(int cleared) {
        int next = (Math.max(0, cleared) / BRACKET_SIZE + 1) * BRACKET_SIZE;
        return next > BRACKET_SIZE * ORDER.size() ? -1 : next;
    }

    public static boolean inventionEligible(int cleared) {
        return cleared >= TierLadder.INVENTION_THRESHOLD;
    }
}
