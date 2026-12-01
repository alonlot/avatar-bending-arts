package com.avatarbending.ability.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The ridden Sand Spout's pure numbers: how tall for a hold, and the funnel's width profile. */
class SandSpoutShapeTest {

    @Test
    void aFullHoldIsAClearlyTallSpoutAndAShortHoldAtLeastFourBlocks() {
        assertTrue(SandSpoutShape.rideHeight(1f, 1f) >= 5f, "full hold: " + SandSpoutShape.rideHeight(1f, 1f));
        assertTrue(SandSpoutShape.rideHeight(1f, 1f) <= 7.01f, "about 5-7 blocks");
        assertTrue(SandSpoutShape.rideHeight(0f, 1f) >= 4f, "a short hold: " + SandSpoutShape.rideHeight(0f, 1f));
    }

    @Test
    void theHeightGrowsWithTheChargeAndTheJingReleaseAndIsCapped() {
        assertTrue(SandSpoutShape.rideHeight(0.5f, 1f) > SandSpoutShape.rideHeight(0.2f, 1f));
        assertTrue(SandSpoutShape.rideHeight(1f, 2f) > SandSpoutShape.rideHeight(1f, 1f));
        assertEquals(SandSpoutShape.rideHeight(1f, 2f), SandSpoutShape.rideHeight(1f, 9f), "a release past 2 adds nothing");
        assertTrue(SandSpoutShape.rideHeight(1f, 2f) <= SandSpoutShape.MAX_HEIGHT);
        assertEquals(SandSpoutShape.rideHeight(1f, 1f), SandSpoutShape.rideHeight(7f, 1f), "charge clamps to 1");
        assertEquals(SandSpoutShape.RIDE_MIN, SandSpoutShape.rideHeight(Float.NaN, Float.NaN), "garbage in, the short ride out");
    }

    @Test
    void theFunnelIsNarrowAtTheFootAndFlaresTowardTheTop() {
        assertEquals(SandSpoutShape.FOOT_WIDTH, SandSpoutShape.width(0f), 1e-4);
        assertEquals(SandSpoutShape.TOP_WIDTH, SandSpoutShape.width(1f), 1e-4);
        float prev = SandSpoutShape.width(0f);
        for (int i = 1; i <= 20; i++) {
            float w = SandSpoutShape.width(i / 20f);
            assertTrue(w >= prev, "never narrows going up, at " + i);
            prev = w;
        }
        assertTrue(SandSpoutShape.width(0.5f) < (SandSpoutShape.FOOT_WIDTH + SandSpoutShape.TOP_WIDTH) / 2f,
                "it flares late: still slim at mid height");
        assertTrue(SandSpoutShape.TOP_WIDTH / SandSpoutShape.FOOT_WIDTH >= 2.5f, "a real funnel, not a pillar");
        assertEquals(SandSpoutShape.width(0f), SandSpoutShape.width(-3f), 1e-6);
        assertEquals(SandSpoutShape.width(1f), SandSpoutShape.width(3f), 1e-6);
    }
}
