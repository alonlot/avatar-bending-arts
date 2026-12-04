package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterChargeVisualTest {
    @Test
    void sizeGrowsFromMinToMaxWithCharge() {
        assertEquals(0.3, WaterChargeVisual.orbSize(0f), 1e-9);
        assertEquals(0.9, WaterChargeVisual.orbSize(1f), 1e-9);
        assertTrue(WaterChargeVisual.orbSize(0.5f) > WaterChargeVisual.orbSize(0.25f));
        assertEquals(0.9, WaterChargeVisual.orbSize(7f), 1e-9);
        assertEquals(0.3, WaterChargeVisual.orbSize(Float.NaN), 1e-9);
    }

    @Test
    void ringAndWidthGrow() {
        assertTrue(WaterChargeVisual.ringRadius(1f) > WaterChargeVisual.ringRadius(0f));
        assertTrue(WaterChargeVisual.ribbonWidth(1f) > WaterChargeVisual.ribbonWidth(0f));
        assertTrue(WaterChargeVisual.drops(1f) > WaterChargeVisual.drops(0f));
    }

    @Test
    void chargeMapsHeldTicks() {
        assertEquals(0f, WaterChargeVisual.charge(0, 30));
        assertEquals(0.5f, WaterChargeVisual.charge(15, 30), 1e-6);
        assertEquals(1f, WaterChargeVisual.charge(99, 30));
        assertEquals(0f, WaterChargeVisual.charge(5, 0));
    }

    @Test
    void spinSpeedsUpAndOnlyShowsAfterAFewTicks() {
        assertTrue(WaterChargeVisual.spin(10, 1f) > WaterChargeVisual.spin(10, 0f));
        assertFalse(WaterChargeVisual.visible(1));
        assertTrue(WaterChargeVisual.visible(WaterChargeVisual.SHOW_AFTER));
    }

    @Test
    void optInIsKeyedByAbilityId() {
        assertTrue(WaterChargeVisual.optedIn("avatarbending:water_whip"));
        assertTrue(WaterChargeVisual.optedIn("water_whip"));
        assertFalse(WaterChargeVisual.optedIn("avatarbending:ice_breath"));
        assertFalse(WaterChargeVisual.optedIn(null));
    }

    @Test
    void ringPointStaysOnTheRing() {
        for (double a = 0; a < 6.3; a += 0.7) {
            double[] p = WaterChargeVisual.ringPoint(0.6, a, 0.7);
            assertEquals(0.6, Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]), 1e-9);
        }
    }

    @Test
    void waterBulletOptsInWithItsOwnTwinLoopLook() {
        assertTrue(WaterChargeVisual.optedIn("avatarbending:water_bullet"));
        assertTrue(WaterChargeVisual.twinLoops("avatarbending:water_bullet"));
        assertFalse(WaterChargeVisual.twinLoops("avatarbending:water_whip"));
        assertFalse(WaterChargeVisual.twinLoops(null));
    }

    @Test
    void twinLoopsGrowThenMergeIntoOneBlockWideRing() {
        assertEquals(0.25, WaterChargeVisual.loopRadius(0f), 1e-9);
        assertEquals(0.5, WaterChargeVisual.loopRadius(1f), 1e-9); // radius 0.5 = a ring 1 block across
        assertEquals(0.0, WaterChargeVisual.mergeFraction(0.3f), 1e-9);
        assertEquals(1.0, WaterChargeVisual.mergeFraction(1f), 1e-9);
        assertEquals(WaterChargeVisual.HAND_SPREAD, WaterChargeVisual.loopSideOffset(0f), 1e-9);
        assertEquals(0.0, WaterChargeVisual.loopSideOffset(1f), 1e-9);
        assertTrue(WaterChargeVisual.loopSideOffset(0.8f) < WaterChargeVisual.loopSideOffset(0.7f));
    }

    @Test
    void waterWhipShowsTwoCirclingWhipsNotTheBulletLoops() {
        assertTrue(WaterChargeVisual.twinWhips("avatarbending:water_whip"));
        assertFalse(WaterChargeVisual.twinWhips("avatarbending:water_bullet"));
        assertTrue(WaterChargeVisual.twinLoops("avatarbending:water_bullet"));
        assertFalse(WaterChargeVisual.twinLoops("avatarbending:water_whip"));
        assertEquals(2.0, WaterChargeVisual.whipLength(1f), 1e-9);
        assertTrue(WaterChargeVisual.whipLength(1f) > WaterChargeVisual.whipLength(0f));
        assertTrue(WaterChargeVisual.whipWidth(1f) > WaterChargeVisual.whipWidth(0f));
    }
}
