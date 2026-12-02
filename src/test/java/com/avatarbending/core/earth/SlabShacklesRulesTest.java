package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlabShacklesRulesTest {

    @Test
    void aTapDoesNotSinkAHoldSinksOneBlockADeepHoldClosesHigherAndHoldsLonger() {
        assertEquals(0, SlabShacklesRules.sinkDepth(0f));
        assertEquals(0, SlabShacklesRules.sinkDepth(0.34f));
        assertEquals(1, SlabShacklesRules.sinkDepth(EarthRules.HOLD_THRESHOLD));
        assertEquals(1, SlabShacklesRules.sinkDepth(1f));
        assertEquals(0, SlabShacklesRules.sinkDepth(Float.NaN));
        assertFalse(SlabShacklesRules.deepSink(0.79f));
        assertTrue(SlabShacklesRules.deepSink(0.8f));
        assertTrue(SlabShacklesRules.closeHeight(1f) > SlabShacklesRules.closeHeight(0.5f));
        assertTrue(SlabShacklesRules.closeHeight(1f) < 1.0, "a 2-block creature sunk one block keeps its head above ground");
        assertTrue(SlabShacklesRules.sinkTicks(1f, 1f) > SlabShacklesRules.sinkTicks(0.5f, 1f));
        assertEquals(SlabShacklesRules.SINK_TICKS, SlabShacklesRules.sinkTicks(0.5f, 1f));
    }

    @Test
    void theTargetIsForcedDownProgressivelyNeverPastTheDepth() {
        int depth = 1;
        int total = SlabShacklesRules.sinkDuration(depth);
        assertEquals(depth * SlabShacklesRules.SINK_TICKS_PER_BLOCK, total);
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
