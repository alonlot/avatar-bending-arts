package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthRulesTest {

    @Test
    void holdThresholdSeparatesTapFromHold() {
        assertFalse(EarthRules.held(0f));
        assertFalse(EarthRules.held(0.34f));
        assertTrue(EarthRules.held(0.35f));
        assertTrue(EarthRules.held(1f));
        assertFalse(EarthRules.held(Float.NaN));
    }

    @Test
    void releaseIsClampedAndNeverBelowOne() {
        assertEquals(1f, EarthRules.clampRelease(0.2f));
        assertEquals(1f, EarthRules.clampRelease(Float.NaN));
        assertEquals(1f, EarthRules.clampRelease(Float.POSITIVE_INFINITY));
        assertEquals(EarthRules.MAX_RELEASE, EarthRules.clampRelease(99f));
        assertEquals(1.5f, EarthRules.clampRelease(1.5f));
    }

    @Test
    void fullJingMakesEverythingBigger() {
        assertTrue(EarthRules.scaled(4f, 2f) > EarthRules.scaled(4f, 1f));
        assertTrue(EarthRules.columnHeight(2f) > EarthRules.columnHeight(1f));
    }

    @Test
    void wallsAreOddWidthAndGrowWithHold() {
        assertEquals(3, EarthRules.wallWidth(0f, 1f));
        assertEquals(3, EarthRules.wallHeight(0f, 1f), "tapped wall stands 3 high: the show's cover wall is well over the bender (was 2)");
        assertEquals(5, EarthRules.wallWidth(1f, 1f));
        assertEquals(4, EarthRules.wallHeight(1f, 1f));
        assertEquals(7, EarthRules.wallWidth(1f, 3f));
        assertEquals(5, EarthRules.wallHeight(1f, 3f));
        for (float c = 0f; c <= 1f; c += 0.1f) {
            for (float r = 1f; r <= 3f; r += 0.25f) assertEquals(1, EarthRules.wallWidth(c, r) % 2, c + " " + r);
        }
    }

    @Test
    void lengthsAreBounded() {
        assertEquals(6, EarthRules.fissureLength(0f, 1f));
        assertEquals(16, EarthRules.fissureLength(1f, 3f));
        assertEquals(4, EarthRules.rutSteps(0f, 1f));
        assertEquals(12, EarthRules.rutSteps(1f, 3f));
        assertEquals(40, EarthRules.scaledTicks(40, 1f, 100));
        assertEquals(100, EarthRules.scaledTicks(40, 3f, 100));
    }

    @Test
    void compressionGathersMoreChunksWithAFullerHoldAndAFullJing() {
        assertEquals(2, EarthRules.compressionChunks(EarthRules.HOLD_THRESHOLD, 1f));
        assertEquals(3, EarthRules.compressionChunks(1f, 1f));
        assertEquals(4, EarthRules.compressionChunks(1f, 1.5f));
        assertEquals(2, EarthRules.compressionChunks(Float.NaN, 1f));
        assertTrue(EarthRules.compressionChunks(1f, 99f) <= 4);
    }

    @Test
    void aDenserRockHitsHarderAndAShortGatherIsLighter() {
        float light = EarthRules.compressedDamage(5f, 10f, 0.4f, 2, 2, 1f);
        float heavy = EarthRules.compressedDamage(5f, 10f, 1f, 3, 3, 1f);
        float shortGather = EarthRules.compressedDamage(5f, 10f, 1f, 1, 3, 1f);
        float jing = EarthRules.compressedDamage(5f, 10f, 1f, 3, 3, 1.5f);
        assertEquals(10f, heavy, 1e-5);
        assertTrue(heavy > light);
        assertTrue(shortGather < heavy);
        assertEquals(15f, jing, 1e-5);
        assertTrue(Float.isFinite(EarthRules.compressedDamage(5f, 10f, 1f, 3, 0, 1f)));
        assertTrue(EarthRules.compressedDamage(5f, 10f, 1f, 0, 3, 1f) > 0f, "a zero gather never reaches the caller, but stays finite");
    }
}
