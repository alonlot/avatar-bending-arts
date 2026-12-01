package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IceSpearRulesTest {
    @Test
    void fiveDiscsInAnEvenFan() {
        assertEquals(-20f, IceSpearRules.discYawOffset(0), 1e-6);
        assertEquals(0f, IceSpearRules.discYawOffset(2), 1e-6);
        assertEquals(20f, IceSpearRules.discYawOffset(4), 1e-6);
        assertEquals(20f, IceSpearRules.discYawOffset(40), 1e-6);
    }

    @Test
    void aFullHoldRaisesATallerSpikeThatThrowsHigher() {
        assertEquals(2, IceSpearRules.spikeHeight(0.6f));
        assertEquals(3, IceSpearRules.spikeHeight(1f));
        assertEquals(2, IceSpearRules.spikeHeight(Float.NaN));
        assertTrue(IceSpearRules.launch(3) > IceSpearRules.launch(2));
        assertTrue(IceSpearRules.launch(2) > 0.3, "a struck creature is thrown clearly upward");
    }

    @Test
    void aHeldMassMakesABiggerSpearWithinBounds() {
        assertEquals(IceSpearRules.SPEAR_SIZE, IceSpearRules.spearSize(Float.NaN), 1e-6);
        assertTrue(IceSpearRules.spearSize(2f) > IceSpearRules.spearSize(1f));
        assertEquals(1.2f, IceSpearRules.spearSize(100f), 1e-6);
        assertEquals(0.35f, IceSpearRules.spearSize(0.01f), 1e-6);
    }
}
