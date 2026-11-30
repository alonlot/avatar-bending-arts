package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterIdsTest {
    @Test
    void pathStripsOnlyOurNamespace() {
        assertEquals("water_whip", WaterIds.path("avatarbending:water_whip"));
        assertEquals("water_whip", WaterIds.path("water_whip"));
        assertEquals("minecraft:water", WaterIds.path("minecraft:water"));
        assertEquals("", WaterIds.path(null));
    }

    @Test
    void familyMatchesRootAndVariantsButNotLookalikes() {
        assertTrue(WaterIds.inFamily("avatarbending:ice_sled", "ice_sled"));
        assertTrue(WaterIds.inFamily("avatarbending:ice_sled_mist_step", "ice_sled"));
        assertFalse(WaterIds.inFamily("avatarbending:ice_sledge", "ice_sled"));
        assertFalse(WaterIds.inFamily("avatarbending:water_whip", "ice_sled"));
    }
}
