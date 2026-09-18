package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WaterProgressionTest {
    private static Set<String> namespaced(String... paths) {
        Set<String> ids = new HashSet<>();
        for (String p : paths) ids.add("avatarbending:" + p);
        return ids;
    }

    @Test
    void allFiveNovicesEarnAdept() {
        assertTrue(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws")));
    }

    @Test
    void bareIdsCountToo() {
        assertTrue(WaterProgression.earnsAdept(Set.of(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws")));
    }

    @Test
    void fourOfFiveDoNot() {
        assertFalse(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield")));
    }

    @Test
    void variantsDoNotStandInForRoots() {
        assertFalse(WaterProgression.earnsAdept(namespaced(
                "stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws_darts")));
    }

    @Test
    void extraAbilitiesAreFine() {
        assertTrue(WaterProgression.earnsAdept(namespaced("stream_the_water", "water_bullet",
                "water_whip", "water_shield", "ice_claws", "fire_fists")));
    }

    @Test
    void nullOrEmptyEarnsNothing() {
        assertFalse(WaterProgression.earnsAdept(null));
        assertFalse(WaterProgression.earnsAdept(Set.of()));
    }
}
