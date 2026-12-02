package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StairRampTest {
    @Test
    void theRampRisesHalfABlockPerStepWithoutAGap() {
        for (int k = 0; k < 12; k++) {
            assertEquals(0.5, StairRamp.surface(5, k + 1) - StairRamp.surface(5, k), 1e-9, "step " + k);
        }
    }

    @Test
    void ranksAlternateBottomAndTopSlabsInPairsOfOneCell() {
        assertFalse(StairRamp.topHalf(0));
        assertTrue(StairRamp.topHalf(1));
        assertFalse(StairRamp.topHalf(2));
        assertEquals(5, StairRamp.cellY(5, 0));
        assertEquals(5, StairRamp.cellY(5, 1));
        assertEquals(6, StairRamp.cellY(5, 2));
        assertEquals(6, StairRamp.cellY(5, 3));
    }

    @Test
    void theRampNeverEndsHigherThanTheFlightItReplaces() {
        for (int k = 0; k < 16; k++) {
            assertTrue(StairRamp.cellY(10, k) <= 10 + k, "step " + k);
        }
    }

    @Test
    void negativeRanksClampToTheFirstStep() {
        assertEquals(StairRamp.cellY(3, 0), StairRamp.cellY(3, -4));
        assertFalse(StairRamp.topHalf(-1));
    }
}
