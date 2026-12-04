package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Spec #11: "hold L: greater height - capped by available water, per canon". */
class SpoutMathTest {
    @Test
    void heightIsCappedByAvailableWater() {
        assertEquals(2, SpoutMath.height(6, 1f));
        assertEquals(5, SpoutMath.height(15, 1f));
        assertTrue(SpoutMath.height(6, 1f) < SpoutMath.height(60, 1f));
    }

    @Test
    void heightIsCappedByTheHoldAndByTheMaximum() {
        assertEquals(3, SpoutMath.height(1000, 0f), "a tap asks for three blocks");
        assertEquals(SpoutMath.MAX_HEIGHT, SpoutMath.height(1000, 1f));
        assertTrue(SpoutMath.height(1000, 0.5f) > SpoutMath.height(1000, 0f));
    }

    @Test
    void noWaterNoSpout() {
        assertEquals(0, SpoutMath.height(0, 1f));
        assertEquals(0, SpoutMath.height(SpoutMath.WATER_PER_BLOCK - 1, 1f));
        assertEquals(0, SpoutMath.height(-5, 1f));
    }

    @Test
    void aBadChargeIsATap() {
        assertEquals(3, SpoutMath.height(1000, Float.NaN));
    }

    @Test
    void aRecountOnlyEverLowersTheRequestedHeight() {
        int requested = SpoutMath.requestedHeight(1f);
        assertEquals(SpoutMath.MAX_HEIGHT, requested);
        assertEquals(5, SpoutMath.cappedHeight(requested, 15));
        assertEquals(1, SpoutMath.cappedHeight(requested, 3), "three sources left: one block");
        assertEquals(0, SpoutMath.cappedHeight(requested, 2), "too little water: no pillar");
        assertEquals(3, SpoutMath.cappedHeight(SpoutMath.requestedHeight(0f), 1000), "never above the ask");
        assertEquals(SpoutMath.height(15, 1f), SpoutMath.cappedHeight(SpoutMath.requestedHeight(1f), 15));
    }

    @Test
    void theMaelstromPullsHarderTowardTheEyeAndNotAtAllOutsideIt() {
        assertTrue(SpoutMath.pull(1, 6) > SpoutMath.pull(5, 6));
        assertEquals(0, SpoutMath.pull(6.5, 6));
        assertEquals(0, SpoutMath.pull(Double.NaN, 6));
        assertTrue(SpoutMath.swirl(3, 6) > 0 && SpoutMath.swirl(3, 6) < SpoutMath.pull(3, 6));
    }

    @Test
    void theMaelstromIsAsWideAsItsPoolAndNoWiderThanTheCap() {
        assertTrue(SpoutMath.maelstromRadius(12) < SpoutMath.maelstromRadius(100));
        assertEquals(2.2, SpoutMath.maelstromRadius(0), 1e-9, "a puddle still turns");
        assertEquals(5.5, SpoutMath.maelstromRadius(100000), 1e-9);
        assertTrue(SpoutMath.maelstromReach(3) > 3, "the pull reaches past the rim");
        assertEquals(8.0, SpoutMath.maelstromReach(50), 1e-9);
    }

    @Test
    void theCoilTightensUpTheColumnAndTheFootFlares() {
        assertTrue(SpoutMath.coilRadius(0) > SpoutMath.coilRadius(1));
        assertTrue(SpoutMath.pillarRadius(0) > SpoutMath.pillarRadius(0.5));
        assertTrue(SpoutMath.pillarRadius(1) > SpoutMath.pillarRadius(0.7));
    }

    @Test
    void theMaelstromFunnelIsSunkenBelowItsRim() {
        assertEquals(SpoutMath.FUNNEL_RIM_Y, SpoutMath.funnelY(0), 1e-9);
        double depth = SpoutMath.funnelY(0) - SpoutMath.funnelY(1);
        assertTrue(depth >= 0.5 && depth <= 1.0, "the eye sits 0.5-1 block under the rim: " + depth);
        assertTrue(SpoutMath.funnelY(0.5) > SpoutMath.funnelY(0.9), "the wall only goes down toward the eye");
        assertTrue(SpoutMath.FUNNEL_FOAM_ARMS >= 3 && SpoutMath.FUNNEL_FOAM_ARMS <= 4);
    }

    @Test
    void theAvatarStateRaisesTheCeilingToTwentyAndHalvesTheWaterPerBlock() {
        assertEquals(12, SpoutMath.maxHeight(false));
        assertEquals(20, SpoutMath.maxHeight(true));
        assertEquals(20, SpoutMath.requestedHeight(1f, true));
        assertEquals(12, SpoutMath.requestedHeight(1f, false), "outside the Avatar State nothing changes");
        // 36 sources: a normal bender gets 12 blocks, the Avatar 20 (needs only 30).
        assertEquals(12, SpoutMath.cappedHeight(20, 36, false), "normal spout stays capped at 12");
        assertEquals(20, SpoutMath.cappedHeight(20, 36, true));
        assertEquals(20, SpoutMath.cappedHeight(20, 30, true));
        assertEquals(19, SpoutMath.cappedHeight(20, 29, true));
        assertEquals(10, SpoutMath.cappedHeight(20, 15, true), "15 sources lift 5 blocks normally, 10 in the Avatar State");
        assertEquals(5, SpoutMath.cappedHeight(20, 15, false));
        assertEquals(1, SpoutMath.cappedHeight(20, 2, true), "two sources: one block");
        assertEquals(0, SpoutMath.cappedHeight(20, 0, true));
        assertEquals(SpoutMath.height(15, 1f), SpoutMath.height(15, 1f, false));
    }

    @Test
    void theTornadoIsAnUprightFunnelThatTravelsThreeBlocksASecondForFour() {
        assertEquals(6.0, SpoutMath.TORNADO_HEIGHT, 1e-9);
        assertEquals(0.6, SpoutMath.tornadoRadius(0), 1e-9);
        assertEquals(2.5, SpoutMath.tornadoRadius(1), 1e-9);
        for (int i = 1; i <= 10; i++) {
            assertTrue(SpoutMath.tornadoRadius(i / 10.0) > SpoutMath.tornadoRadius((i - 1) / 10.0), "it only opens upward");
        }
        assertEquals(3.0, SpoutMath.TORNADO_SPEED * 20, 1e-9, "3 blocks per second");
        assertEquals(4.0, SpoutMath.TORNADO_TICKS / 20.0, 1e-9, "for 4 seconds");
        assertEquals(12.0, SpoutMath.tornadoTravel(SpoutMath.TORNADO_TICKS), 1e-9);
        assertEquals(12.0, SpoutMath.tornadoTravel(10_000), 1e-9, "it stops after its life");
        assertEquals(0.0, SpoutMath.tornadoTravel(-3), 1e-9);
    }

    @Test
    void theTornadoThrowsWhatItPassesUpAndOutOfItsPath() {
        double[] a = SpoutMath.tornadoThrow(0.4, 0.0, 0, 1);
        double[] b = SpoutMath.tornadoThrow(-0.4, 0.0, 0, 1);
        assertTrue(a[1] > 0.8 && b[1] > 0.8, "up");
        assertTrue(a[0] * b[0] < 0, "opposite sides go opposite ways");
        assertTrue(a[2] > 0 && b[2] > 0, "and are carried a little with the funnel");
        double[] dead = SpoutMath.tornadoThrow(0, 0, 0, 1);
        assertTrue(Math.abs(dead[0]) > 0.5, "dead on the axis it is still flung aside");
    }
}
