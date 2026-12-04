package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pakku's snare ring (round-2 item 01): radius, tube, tilt, precession, hold, close timing and the confinement. */
class WaterSnareRulesTest {
    @Test
    void theRingIsBigAndItsTubeIsFatAndRound() {
        assertTrue(WaterSnareRules.RADIUS >= 2.5 && WaterSnareRules.RADIUS <= 3.0, "radius 2.5 to 3");
        assertEquals(0.45, WaterSnareRules.TUBE_THICKNESS, 1e-9);
        assertEquals(12.0, WaterSnareRules.RANGE, 1e-9);
        assertTrue(WaterSnareRules.inRange(12.0) && WaterSnareRules.inRange(3.0));
        assertFalse(WaterSnareRules.inRange(12.1));
        assertFalse(WaterSnareRules.inRange(Double.NaN));
        assertFalse(WaterSnareRules.inRange(-1));
    }

    @Test
    void itGrowsToFullSizeThenHolds() {
        assertEquals(0.0, WaterSnareRules.radiusAt(0, -1), 1e-9);
        assertTrue(WaterSnareRules.radiusAt(3, -1) > 0.5 * WaterSnareRules.RADIUS, "fast at first");
        assertEquals(WaterSnareRules.RADIUS, WaterSnareRules.radiusAt(WaterSnareRules.GROW_TICKS, -1), 1e-9);
        assertEquals(WaterSnareRules.RADIUS, WaterSnareRules.radiusAt(60, -1), 1e-9);
    }

    @Test
    void itHoldsFourAndAHalfSecondsThenTightensOverFourTenthsOfASecondToSixTenthsOfABlock() {
        assertEquals(90, WaterSnareRules.HOLD_TICKS);
        assertEquals(8, WaterSnareRules.CLOSE_TICKS);
        assertEquals(0.6, WaterSnareRules.CLOSE_RADIUS, 1e-9);
        double start = WaterSnareRules.radiusAt(100, 0);
        assertEquals(WaterSnareRules.RADIUS, start, 1e-9);
        double mid = WaterSnareRules.radiusAt(100, WaterSnareRules.CLOSE_TICKS / 2.0);
        assertTrue(mid < start && mid > WaterSnareRules.CLOSE_RADIUS, "part way");
        assertEquals(WaterSnareRules.CLOSE_RADIUS, WaterSnareRules.radiusAt(100, WaterSnareRules.CLOSE_TICKS), 1e-9);
        double prev = Double.MAX_VALUE;
        for (int c = 0; c <= WaterSnareRules.CLOSE_TICKS; c++) {
            double r = WaterSnareRules.radiusAt(100, c);
            assertTrue(r <= prev + 1e-12, "never opens while closing");
            prev = r;
        }
        assertFalse(WaterSnareRules.closed(WaterSnareRules.CLOSE_TICKS - 1));
        assertTrue(WaterSnareRules.closed(WaterSnareRules.CLOSE_TICKS));
        assertTrue(WaterSnareRules.lifeTicks() > WaterSnareRules.HOLD_TICKS + WaterSnareRules.CLOSE_TICKS,
                "the construct outlives the hold and the close");
    }

    @Test
    void itIsTiltedFortyDegreesAndPrecessesOnceEveryTwelveTenthsOfASecond() {
        for (int age = 0; age < 48; age += 3) {
            assertEquals(40.0, WaterSnareRules.tiltOf(WaterSnareRules.normalAt(age)), 1e-6, "tilt stays at 40 degrees");
            double[] n = WaterSnareRules.normalAt(age);
            assertEquals(1.0, Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]), 1e-9);
        }
        double[] a = WaterSnareRules.normalAt(0);
        double[] full = WaterSnareRules.normalAt(WaterSnareRules.PRECESSION_TICKS);
        assertEquals(a[0], full[0], 1e-9);
        assertEquals(a[2], full[2], 1e-9);
        assertEquals(24, WaterSnareRules.PRECESSION_TICKS, "1.2 s");
        double[] half = WaterSnareRules.normalAt(WaterSnareRules.PRECESSION_TICKS / 2.0);
        assertEquals(-a[0], half[0], 1e-9, "half a turn later it leans the other way");
        assertEquals(a[1], half[1], 1e-9, "the same tilt");
    }

    @Test
    void aHeldCreatureCannotLeaveTheRingAndOneInsideIsLeftAlone() {
        double[] inside = WaterSnareRules.confine(1.0, 0.5, WaterSnareRules.RADIUS);
        assertEquals(1.0, inside[0], 1e-12);
        assertEquals(0.5, inside[1], 1e-12);
        double[] out = WaterSnareRules.confine(6.0, 8.0, WaterSnareRules.RADIUS); // 10 blocks away
        assertEquals(WaterSnareRules.RADIUS - WaterSnareRules.CONFINE_MARGIN, Math.hypot(out[0], out[1]), 1e-9);
        assertEquals(0.75, out[0] / out[1], 1e-9, "pulled straight back toward the centre");
        double[] tight = WaterSnareRules.confine(2.0, 0.0, WaterSnareRules.CLOSE_RADIUS);
        assertEquals(0.0, Math.hypot(tight[0], tight[1]), 1e-9, "a closed ring leaves no room (margin eats the radius)");
        double[] centre = WaterSnareRules.confine(0, 0, 1.0);
        assertEquals(0.0, centre[0] + centre[1], 1e-12);
    }

    @Test
    void theTubeColoursAreTheShowsShadeBodyAndHighlight() {
        assertEquals(0x5481b9, WaterSnareRules.colourAt(0.0));
        assertEquals(0xabcbe8, WaterSnareRules.colourAt(0.4));
        assertEquals(0xc3def1, WaterSnareRules.colourAt(0.8));
        assertEquals(0xd5ebf6, WaterSnareRules.colourAt(1.0));
        assertEquals(0x5481b9, WaterSnareRules.colourAt(-3));
        assertEquals(0xd5ebf6, WaterSnareRules.colourAt(9));
    }

    @Test
    void theKnockdownDamagesAndShoves() {
        assertTrue(WaterSnareRules.CLOSE_DAMAGE > 0f);
        assertTrue(WaterSnareRules.KNOCKDOWN_PUSH > 0.5 && WaterSnareRules.KNOCKDOWN_LIFT > 0);
        assertEquals(3, WaterSnareRules.HOLD_SLOWNESS, "Slowness IV");
        assertEquals(40, WaterSnareRules.DOWN_SLOWNESS_TICKS, "for 2 s");
    }
}
