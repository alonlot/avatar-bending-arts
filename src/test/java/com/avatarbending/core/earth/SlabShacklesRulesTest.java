package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlabShacklesRulesTest {

    @Test
    void aTapDoesNotSinkAHoldSinksToTheNeckADeepHoldClosesHigherAndHoldsLonger() {
        assertEquals(0, SlabShacklesRules.sinkAmount(0f, 1.95), 1e-9);
        assertEquals(0, SlabShacklesRules.sinkAmount(0.34f, 1.95), 1e-9);
        assertEquals(1.5, SlabShacklesRules.sinkAmount(EarthRules.HOLD_THRESHOLD, 1.95), 1e-9);
        assertEquals(0, SlabShacklesRules.sinkAmount(Float.NaN, 1.95), 1e-9);
        assertFalse(SlabShacklesRules.deepSink(0.79f));
        assertTrue(SlabShacklesRules.deepSink(0.8f));
        assertTrue(SlabShacklesRules.closeHeight(1f) > SlabShacklesRules.closeHeight(0.5f));
        assertTrue(SlabShacklesRules.closeHeight(1f) <= 0.15, "the neck ring is flat (about 0.1 high), not a collar");
        assertTrue(SlabShacklesRules.sinkTicks(1f, 1f) > SlabShacklesRules.sinkTicks(0.5f, 1f));
        assertEquals(SlabShacklesRules.SINK_TICKS, SlabShacklesRules.sinkTicks(0.5f, 1f));
    }

    @Test
    void theTargetSinksToItsHeightMinusHeadOutSoTheEyesStayAboveTheSurface() {
        // zombie / husk 1.95 (eye 1.74), player 1.8 (eye 1.62), villager 1.95, iron golem 2.7, chicken 0.7
        double[][] mobs = {{1.95, 1.74}, {1.8, 1.62}};
        for (double[] m : mobs) {
            double sunk = SlabShacklesRules.sinkAmount(1f, m[0]);
            assertEquals(m[0] - SlabShacklesRules.HEAD_OUT, sunk, 1e-9);
            assertTrue(m[1] - sunk > 0.0, "eyes above the surface for height " + m[0]);
            assertTrue(m[0] - sunk > 0.0, "head stays out");
        }
        assertEquals(1.5, SlabShacklesRules.sinkAmount(1f, 1.95), 1e-9, "about 1.5 blocks for a zombie");
        assertEquals(2, SlabShacklesRules.pitBlocks(1.5));
        assertEquals(1, SlabShacklesRules.pitBlocks(1.0));
        assertEquals(0, SlabShacklesRules.pitBlocks(0));
        assertTrue(SlabShacklesRules.sinkAmount(1f, 0.5) < 0.5, "a small creature is never swallowed");
        assertTrue(SlabShacklesRules.sinkAmount(1f, 9.0) <= SlabShacklesRules.MAX_SINK);
        assertEquals(SlabShacklesRules.MAX_PIT_BLOCKS, SlabShacklesRules.pitBlocks(9.0));
    }

    @Test
    void hipToChinTakesAboutSevenTenthsOfASecond() {
        double depth = SlabShacklesRules.sinkAmount(1f, 1.95);
        int total = SlabShacklesRules.sinkDuration(depth);
        assertTrue(total >= 40 && total <= 50, "whole sink about 2 s: " + total);
        int from = -1, to = -1;
        for (int t = 0; t <= total; t++) {
            double s = SlabShacklesRules.sunkAt(t, depth);
            if (from < 0 && s >= 0.9) from = t;   // hip (about 0.9 above the feet)
            if (to < 0 && s >= 1.3) to = t;       // chin
        }
        int ticks = to - from;
        assertTrue(ticks >= 9 && ticks <= 16, "hip to chin in about 0.7 s (14 ticks): " + ticks);
    }

    @Test
    void theTargetIsForcedDownProgressivelyNeverPastTheDepth() {
        double depth = 1.5;
        int total = SlabShacklesRules.sinkDuration(depth);
        assertEquals(Math.round(depth * SlabShacklesRules.SINK_TICKS_PER_BLOCK), total);
        assertEquals(0.0, SlabShacklesRules.sunkAt(0, depth), 1e-9);
        double last = 0;
        for (int t = 1; t <= total; t++) {
            double now = SlabShacklesRules.sunkAt(t, depth);
            assertTrue(now > last, "sinking must advance every tick: tick " + t);
            last = now;
        }
        assertEquals(depth, SlabShacklesRules.sunkAt(total, depth), 1e-9);
        assertEquals(depth, SlabShacklesRules.sunkAt(total + 10, depth), 1e-9);
        assertTrue(SlabShacklesRules.sunkAt(1, depth) < depth / (double) total,
                "the pull starts slowly (the earth takes hold first)");
    }

    @Test
    void bindingsScaleWithTheJingReleaseAndAreCapped() {
        assertEquals(SlabShacklesRules.CUFF_TICKS, SlabShacklesRules.bindTicks(SlabShacklesRules.CUFF_TICKS, 1f));
        assertEquals(2 * SlabShacklesRules.SINK_TICKS, SlabShacklesRules.bindTicks(SlabShacklesRules.SINK_TICKS, 2f));
        assertEquals(SlabShacklesRules.MAX_TICKS, SlabShacklesRules.bindTicks(200, 3f));
    }

    @Test
    void slabShacklesOnlyLandOnARootedDownedOrSlowedTarget() {
        assertFalse(SlabShacklesRules.shacklesLand(false, false, false));
        assertTrue(SlabShacklesRules.shacklesLand(true, false, false));
        assertTrue(SlabShacklesRules.shacklesLand(false, true, false));
        assertTrue(SlabShacklesRules.shacklesLand(false, false, true));
    }

    @Test
    void theSlabsRiseThenClapAndTheCuffsSnapOnTheClipBeats() {
        assertTrue(SlabShacklesRules.SLAB_CLAP_TICK > SlabShacklesRules.SLAB_RISE_TICKS);
        assertTrue(SlabShacklesRules.CUFF_SNAP_TICK > 0);
        // the clap comes 0.3 s before the cuffs close, after 0.3 - 0.4 s of anticipation
        assertEquals(6, SlabShacklesRules.CUFF_SNAP_TICK);
        assertTrue(SlabShacklesRules.CUFF_CLAP_TICK >= 6 && SlabShacklesRules.CUFF_CLAP_TICK <= 8);
    }

    @Test
    void aRefusedShackleStillShowsTheSlabsRisingBeforeTheyFallShort() {
        assertTrue(SlabShacklesRules.SLAB_FAIL_TICKS > SlabShacklesRules.SLAB_RISE_TICKS + 4,
                "the slabs are visible rising and leaning in before they crumble");
        assertTrue(SlabShacklesRules.SLAB_FAIL_TICKS < SlabShacklesRules.SHACKLE_TICKS);
    }

    @Test
    void theGripRingTightensAsTheHoldCharges() {
        assertTrue(SlabShacklesRules.gripRadius(0f) > SlabShacklesRules.gripRadius(0.5f));
        assertTrue(SlabShacklesRules.gripRadius(0.5f) > SlabShacklesRules.gripRadius(1f));
        assertTrue(SlabShacklesRules.gripRadius(1f) > 0.4);
        assertEquals(SlabShacklesRules.gripRadius(1f), SlabShacklesRules.gripRadius(5f), 1e-9);
    }
}
