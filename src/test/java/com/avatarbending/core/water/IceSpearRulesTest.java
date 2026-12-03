package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IceSpearRulesTest {
    @Test
    void fiveDiscsInAnEvenFan() {
        assertEquals(-28f, IceSpearRules.discYawOffset(0), 1e-6);
        assertEquals(0f, IceSpearRules.discYawOffset(2), 1e-6);
        assertEquals(28f, IceSpearRules.discYawOffset(4), 1e-6);
        assertEquals(28f, IceSpearRules.discYawOffset(40), 1e-6);
    }

    @Test
    void aFullHoldRaisesATallerSpikeThatThrowsHigher() {
        assertEquals(4, IceSpearRules.spikeHeight(0.6f, 0));
        assertEquals(5, IceSpearRules.spikeHeight(1f, 0));
        assertEquals(4, IceSpearRules.spikeHeight(Float.NaN, 5));
        assertEquals(6, IceSpearRules.spikeHeight(1f, IceSpearRules.DEEP_WATER), "deep water raises the tallest spire");
        assertTrue(IceSpearRules.launch(5) >= IceSpearRules.launch(4));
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

    @Test
    void theSpireTapersFromANineBlockFootToASingleShaft() {
        for (int h = IceSpearRules.SPIRE_MIN; h <= IceSpearRules.SPIRE_DEEP; h++) {
            assertEquals(9, IceSpearRules.spireCells(h, 0).length, "3x3 foot at height " + h);
            assertEquals(1, IceSpearRules.spireCells(h, h - 1).length, "1x1 top at height " + h);
            int previous = 99;
            for (int y = 0; y < h; y++) {
                int n = IceSpearRules.spireCells(h, y).length;
                assertTrue(n <= previous, "never widens going up");
                previous = n;
            }
        }
        assertEquals(5, IceSpearRules.spireCells(4, 2).length, "a 4-tall spire is 3x3, 3x3, plus, 1x1");
        assertEquals(5, IceSpearRules.spireCells(6, 3).length);
        assertEquals(9 + 9 + 5 + 1, IceSpearRules.spireBlocks(4));
        assertTrue(IceSpearRules.spireBlocks(6) <= 64, "within the per-cast edit cap");
    }
}
