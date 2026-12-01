package com.avatarbending.core.water;

import java.util.List;

/**
 * Betrothal necklaces (water spec 6, ruling B-11): hand-carved, no single standard design. Pure rules.
 * The three fixed motifs are Water Tribe emblems: the tribe insignia, the full moon, the ocean wave.
 */
public final class BetrothalRules {
    public static final int RANGE_BLOCKS = 16;
    public static final float SHARED_REGEN_PER_SECOND = 1.0f;
    public static final List<String> MOTIFS = List.of("tribe_insignia", "full_moon", "ocean_wave");

    private BetrothalRules() {}

    public static boolean sharesChi(boolean sameDimension, double distanceSq) {
        return sameDimension && distanceSq <= (double) RANGE_BLOCKS * RANGE_BLOCKS;
    }

    public static String nextMotif(String current) {
        int i = MOTIFS.indexOf(current);
        return i < 0 ? MOTIFS.get(0) : MOTIFS.get((i + 1) % MOTIFS.size());
    }

    /** 0, 1, 2 for the three motifs (an item model property); an unknown or missing motif shows the insignia. */
    public static int motifIndex(String motif) {
        return Math.max(0, MOTIFS.indexOf(motif));
    }
}
