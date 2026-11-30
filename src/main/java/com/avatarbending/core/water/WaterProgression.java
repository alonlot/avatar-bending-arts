package com.avatarbending.core.water;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Deviation D9 (ruling P-5): a water bender is promoted to ADEPT on learning all five Novice
 * abilities (water spec section 2 Novice table, #1-#5). Learning teaches the family root (1D
 * ruling R-INPUT), so the check is on roots only. Pure.
 */
public final class WaterProgression {
    public static final List<String> NOVICE_FAMILIES = List.of(
            "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws");

    private WaterProgression() {}

    public static boolean earnsAdept(Set<String> learnedIds) {
        if (learnedIds == null || learnedIds.isEmpty()) return false;
        Set<String> paths = new HashSet<>();
        for (String id : learnedIds) paths.add(WaterIds.path(id));
        return paths.containsAll(NOVICE_FAMILIES);
    }
}
