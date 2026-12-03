package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Round-2 items 02 and 13: the big-source ground wave and the water curtain, pure numbers. */
class BigWaterRulesTest {
    @Test
    void largeSourceIsALakeNotTheStagedPool() {
        assertFalse(BigWaterRules.isLarge(12), "the recorder's 12 block pool is an ordinary source");
        assertFalse(BigWaterRules.isLarge(19));
        assertTrue(BigWaterRules.isLarge(20), "the show's curtain needs 20+ blocks");
        assertTrue(BigWaterRules.isLarge(54));
    }

    @Test
    void waveIsTwoAndAHalfByOnePointTwoAtFullCharge() {
        assertEquals(2.5f, BigWaterRules.waveWidth(BigWaterRules.WAVE_REF_SIZE), 1e-4);
        assertEquals(1.2f, BigWaterRules.waveHeight(BigWaterRules.WAVE_REF_SIZE), 1e-4);
        assertEquals(1.08f, BigWaterRules.WAVE_REF_SIZE, 1e-4);
        // the curtain's flood is 5 wide
        assertEquals(5.0f, BigWaterRules.waveWidth(BigWaterRules.FLOOD_SIZE), 1e-4);
        assertTrue(BigWaterRules.waveHeight(BigWaterRules.FLOOD_SIZE) <= 1.8f);
        assertEquals(2.5f, BigWaterRules.waveWidth(Float.NaN), 1e-4, "a bad size falls back to the reference");
    }

    @Test
    void waveRunsSixBlocksASecondForTwelveBlocks() {
        assertEquals(6.0, BigWaterRules.WAVE_SPEED * 20, 1e-9);
        assertEquals(12.0, BigWaterRules.WAVE_RANGE, 1e-9);
        int ticks = BigWaterRules.waveTicks();
        assertTrue(ticks >= 38 && ticks <= 42, "a visible run of about 2 s, was " + ticks);
    }

    @Test
    void waveClimbsAStepPerBlockOfRunButBreaksOnAWall() {
        // stairs: the floor rises 1 per block of run = 0.3 per tick at the wave's speed; the wave keeps up
        double y = 0;
        for (int i = 0; i < 10; i++) y = BigWaterRules.followHeight(y, (i + 1) * 0.3);
        assertEquals(3.0, y, 1e-9, "it hugs a 1:1 staircase");
        // a sudden step of one block is taken within three ticks (climb 0.34 a tick)
        double a = 0;
        for (int i = 0; i < 3; i++) a = BigWaterRules.followHeight(a, 1.0);
        assertEquals(1.0, a, 1e-9);
        assertEquals(0.34, BigWaterRules.followHeight(0, 1.0), 1e-9, "rate limited");
        assertEquals(-0.5, BigWaterRules.followHeight(0, -3.0), 1e-9, "drops faster than it climbs");
        assertEquals(2.0, BigWaterRules.followHeight(2.0, Double.NaN), 1e-9, "no floor: it holds");
        assertFalse(BigWaterRules.blocked(0, 1.0), "one block is a step");
        assertTrue(BigWaterRules.blocked(0, 2.0), "two blocks is a wall");
    }

    @Test
    void curtainIsSixTallFiveWideAndTopplesForward() {
        assertEquals(6f, BigWaterRules.CURTAIN_HEIGHT);
        assertEquals(5f, BigWaterRules.CURTAIN_WIDTH);
        assertEquals(0f, BigWaterRules.rise(0), 1e-6);
        assertEquals(1f, BigWaterRules.rise(BigWaterRules.RISE_TICKS), 1e-6);
        assertTrue(BigWaterRules.rise(6) > 0.4f && BigWaterRules.rise(6) < 0.6f);
        assertEquals(0f, BigWaterRules.lean(0));
        assertEquals(90f, BigWaterRules.lean(BigWaterRules.TOPPLE_TICKS), 1e-4);
        // it starts slowly and falls faster
        assertTrue(BigWaterRules.lean(3) < 10f);
        assertTrue(BigWaterRules.lean(8) - BigWaterRules.lean(7) > BigWaterRules.lean(2) - BigWaterRules.lean(1));
        assertTrue(BigWaterRules.STAND_TICKS <= BigWaterRules.TOPPLE_WINDOW_TICKS, "left alone it falls inside the 3 s window");
    }

    @Test
    void crashZoneIsFiveWideSixForwardThreeHigh() {
        assertTrue(BigWaterRules.inCrashZone(3, 0, 0));
        assertTrue(BigWaterRules.inCrashZone(6, 2.5, 3));
        assertTrue(BigWaterRules.inCrashZone(0, -2.4, 0));
        assertFalse(BigWaterRules.inCrashZone(6.5, 0, 0), "past the reach");
        assertFalse(BigWaterRules.inCrashZone(3, 2.6, 0), "outside the width");
        assertFalse(BigWaterRules.inCrashZone(3, 0, 3.5), "above the crash");
        assertFalse(BigWaterRules.inCrashZone(-2, 0, 0), "behind the wall");
    }
}
