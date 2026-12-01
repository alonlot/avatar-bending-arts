package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BetrothalRulesTest {
    @Test
    void partnersShareChiOnlyWhenNearAndInTheSameDimension() {
        assertTrue(BetrothalRules.sharesChi(true, 15.9 * 15.9));
        assertTrue(BetrothalRules.sharesChi(true, 16.0 * 16.0));
        assertFalse(BetrothalRules.sharesChi(true, 16.1 * 16.1));
        assertFalse(BetrothalRules.sharesChi(false, 1.0));
    }

    @Test
    void motifsCycleThroughTheCarvedDesigns() {
        assertEquals("full_moon", BetrothalRules.nextMotif("tribe_insignia"));
        assertEquals("ocean_wave", BetrothalRules.nextMotif("full_moon"));
        assertEquals("tribe_insignia", BetrothalRules.nextMotif("ocean_wave"));
        assertEquals("tribe_insignia", BetrothalRules.nextMotif(""), "an uncarved pendant starts at the insignia");
        assertEquals("tribe_insignia", BetrothalRules.nextMotif("dragon"), "unknown motifs reset");
    }

    @Test
    void motifIndexNumbersTheThreeModels() {
        assertEquals(0, BetrothalRules.motifIndex("tribe_insignia"));
        assertEquals(1, BetrothalRules.motifIndex("full_moon"));
        assertEquals(2, BetrothalRules.motifIndex("ocean_wave"));
        assertEquals(0, BetrothalRules.motifIndex(""));
        assertEquals(3, BetrothalRules.MOTIFS.size());
    }
}
