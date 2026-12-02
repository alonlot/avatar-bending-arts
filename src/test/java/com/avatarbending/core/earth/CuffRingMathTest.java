package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CuffRingMathTest {
    @Test
    void theCuffsAreOneAndAHalfTimesTheFirstPass() {
        assertEquals(1.5, CuffRingMath.SCALE, 1e-9);
        assertEquals(0.3, CuffRingMath.RING_RADIUS, 1e-9);
        assertEquals(0.45, CuffRingMath.RING_HEIGHT, 1e-9);
    }

    @Test
    void theRingRisesThenStandsOpenThenSnapsShutOnTheSnapTick() {
        int snap = SlabShacklesRules.CUFF_SNAP_TICK;
        assertEquals(0.0, CuffRingMath.rise(0), 1e-9);
        assertEquals(1.0, CuffRingMath.rise(CuffRingMath.RISE_TICKS), 1e-9);
        assertEquals(1.0 + CuffRingMath.OPEN_EXTRA, CuffRingMath.openness(0, snap), 1e-9);
        assertEquals(1.0 + CuffRingMath.OPEN_EXTRA, CuffRingMath.openness(snap - CuffRingMath.CLOSE_TICKS, snap), 1e-9);
        assertEquals(1.0, CuffRingMath.openness(snap, snap), 1e-9);
        assertEquals(1.0, CuffRingMath.openness(snap + 40, snap), 1e-9);
        double prev = Double.MAX_VALUE;
        for (int t = 0; t <= snap + 2; t++) {
            double o = CuffRingMath.openness(t, snap);
            assertTrue(o <= prev + 1e-9, "the ring only closes, tick " + t);
            prev = o;
        }
    }

    @Test
    void theRingIsClosedAroundTheAnkle() {
        int n = CuffRingMath.SEGMENTS;
        double r = CuffRingMath.RING_RADIUS;
        double len = CuffRingMath.segmentLength(r, n);
        double chord = 2 * r * Math.sin(Math.PI / n);
        assertTrue(len >= chord, "no gaps in the shut ring: " + len + " vs " + chord);
        assertEquals(0.0, CuffRingMath.angle(0, n), 1e-9);
        assertEquals(Math.PI, CuffRingMath.angle(n / 2, n), 1e-9);
    }

    @Test
    void theAnklesStandApart() {
        assertTrue(CuffRingMath.ankleOffset(0.6) > 0.12);
        assertTrue(CuffRingMath.ankleOffset(0.6) < 0.3);
        assertEquals(CuffRingMath.ankleOffset(0.6), CuffRingMath.ankleOffset(Double.NaN), 1e-9);
        assertTrue(CuffRingMath.ankleOffset(1.4) > CuffRingMath.ankleOffset(0.6));
    }

    @Test
    void theClapComesSixTicksBeforeTheCuffsClose() {
        assertEquals(6, SlabShacklesRules.CUFF_SNAP_TICK);
        assertEquals(0.35f, SlabShacklesRules.CUFF_CLAP_TICK / 20f, 1e-6);
    }
}
