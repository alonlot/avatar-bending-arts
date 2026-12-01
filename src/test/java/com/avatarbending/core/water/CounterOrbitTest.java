package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CounterOrbitTest {
    private static final double EPS = 1e-6;

    @Test
    void startsWhereTheConstructWasSeized() {
        double[] p = CounterOrbit.position(0, 0, 0, 4, 0.5, 0, 0);
        assertEquals(4, p[0], EPS);
        assertEquals(0, p[2], EPS);
        assertEquals(0.5, p[1], EPS);
    }

    @Test
    void sweepsAFullTurnAndEndsOnItsStartingBearingAtTheCloseRadius() {
        double[] end = CounterOrbit.position(0, 0, 0, 4, 0.5, 0, 1);
        assertEquals(CounterOrbit.HOLD_RADIUS, end[0], EPS);
        assertEquals(0, end[2], EPS);
        assertEquals(CounterOrbit.HOLD_HEIGHT, end[1], EPS);
    }

    @Test
    void passesBesideTheBenderOnTheWay() {
        double[] mid = CounterOrbit.position(0, 0, 0, 4, 0.5, 0, 0.5);
        assertTrue(mid[0] < 0, "half way round it is behind the bender: " + mid[0]);
        double r = Math.hypot(mid[0], mid[2]);
        assertTrue(r <= 4 && r >= CounterOrbit.HOLD_RADIUS - EPS, "radius draws in, never past the hold radius: " + r);
    }

    @Test
    void radiusNeverGrowsAndClampsOutOfRangeProgress() {
        double last = 99;
        for (int i = 0; i <= 20; i++) {
            double[] p = CounterOrbit.position(0, 0, 0, 3, 0.5, 3, i / 20.0);
            double r = Math.hypot(p[0], p[2]);
            assertTrue(r <= last + 1e-9);
            last = r;
        }
        assertArrayEquals(CounterOrbit.position(0, 0, 0, 4, 0.5, 0, 1),
                CounterOrbit.position(0, 0, 0, 4, 0.5, 0, 7), EPS);
        assertArrayEquals(CounterOrbit.position(0, 0, 0, 4, 0.5, 0, 0),
                CounterOrbit.position(0, 0, 0, 4, 0.5, 0, -3), EPS);
    }

    @Test
    void aConstructSeizedOnTheBendersOwnSpotStillGetsAnOrbit() {
        double[] p = CounterOrbit.position(0, 0, 0, 0, 0.5, 0, 0.5);
        assertTrue(Double.isFinite(p[0]) && Double.isFinite(p[1]) && Double.isFinite(p[2]));
    }
}
