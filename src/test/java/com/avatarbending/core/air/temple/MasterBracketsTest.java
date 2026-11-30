package com.avatarbending.core.air.temple;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MasterBracketsTest {
    @Test
    void oneTechniquePerSixTiers() {
        assertTrue(MasterBrackets.earned(5, false).isEmpty());
        assertEquals(java.util.List.of("avatarbending:air_scooter"), MasterBrackets.earned(6, false));
        assertEquals(5, MasterBrackets.earned(35, false).size());
        assertEquals(6, MasterBrackets.earned(36, false).size());
        assertFalse(MasterBrackets.earned(36, false).contains(MasterBrackets.YANGCHEN),
                "Yangchen's technique is for the anointed only");
    }

    @Test
    void theAnointedHaveEverything() {
        var all = MasterBrackets.earned(30, true);
        assertTrue(all.containsAll(MasterBrackets.ORDER));
        assertTrue(all.contains(MasterBrackets.YANGCHEN));
    }

    @Test
    void airScooterComesFirstBecauseItIsTheInventionKey() {
        assertEquals("avatarbending:air_scooter", MasterBrackets.ORDER.get(0));
    }

    @Test
    void inventionPathOpensAtThirty() {
        assertFalse(MasterBrackets.inventionEligible(29));
        assertTrue(MasterBrackets.inventionEligible(30));
        assertEquals(12, MasterBrackets.nextThreshold(7));
        assertEquals(-1, MasterBrackets.nextThreshold(36));
    }
}
