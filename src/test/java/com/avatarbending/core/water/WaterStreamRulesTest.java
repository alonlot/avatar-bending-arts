package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterStreamRulesTest {
    @Test
    void aTapTakesOneBlockAndAFullHoldThree() {
        assertEquals(1, WaterStreamRules.blocksToDraw(0f));
        assertEquals(1, WaterStreamRules.blocksToDraw(0.2f));
        assertEquals(2, WaterStreamRules.blocksToDraw(0.5f));
        assertEquals(3, WaterStreamRules.blocksToDraw(1f));
        assertEquals(3, WaterStreamRules.blocksToDraw(9f), "clamped");
        assertEquals(1, WaterStreamRules.blocksToDraw(-1f));
        assertEquals(1, WaterStreamRules.blocksToDraw(Float.NaN));
    }

    @Test
    void theMassGrowsByWhatWasTakenAndAtLeastOneBlockCapped() {
        assertEquals(1, WaterStreamRules.volumeAfterDraw(0, 0, 8), "a skin / rain draw lifts one block's worth");
        assertEquals(3, WaterStreamRules.volumeAfterDraw(0, 3, 8));
        assertEquals(5, WaterStreamRules.volumeAfterDraw(2, 3, 8));
        assertEquals(8, WaterStreamRules.volumeAfterDraw(7, 3, 8));
        assertEquals(1, WaterStreamRules.volumeAfterDraw(-4, -2, 8));
    }

    @Test
    void theMoonScalesTheSizeNotTheBlocks() {
        assertEquals(2f, WaterStreamRules.lunarSize(1f, 2f), 1e-6f);
        assertEquals(0.5f, WaterStreamRules.lunarSize(1f, 0.1f), 1e-6f, "floored at half");
        assertEquals(1f, WaterStreamRules.lunarSize(1f, Float.NaN), 1e-6f);
    }

    @Test
    void whatCannotGoBackGoesToTheSkin() {
        assertEquals(0, WaterStreamRules.leftoverAfterReturn(3, 3));
        assertEquals(1, WaterStreamRules.leftoverAfterReturn(2, 1));
        assertEquals(0, WaterStreamRules.leftoverAfterReturn(1, 4));
    }
}
