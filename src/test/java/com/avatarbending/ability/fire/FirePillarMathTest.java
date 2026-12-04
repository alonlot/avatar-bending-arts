package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FirePillarMathTest {

    @Test
    void heightRisesStandsAndSinks() {
        double full = FirePillarMath.HEIGHT;
        assertEquals(0.0, FirePillarMath.heightAt(-1, full));
        assertTrue(FirePillarMath.heightAt(0, full) > 0.0 && FirePillarMath.heightAt(0, full) < full);
        double prev = 0;
        for (int a = 0; a < FirePillarMath.RISE_TICKS; a++) {
            double h = FirePillarMath.heightAt(a, full);
            assertTrue(h > prev, "rising at " + a);
            prev = h;
        }
        for (int a = FirePillarMath.RISE_TICKS; a < FirePillarMath.RISE_TICKS + FirePillarMath.STAND_TICKS; a++) {
            assertEquals(full, FirePillarMath.heightAt(a, full), 1e-9, "standing at " + a);
        }
        prev = full;
        for (int a = FirePillarMath.RISE_TICKS + FirePillarMath.STAND_TICKS; a < FirePillarMath.LIFE_TICKS; a++) {
            double h = FirePillarMath.heightAt(a, full);
            assertTrue(h < prev, "sinking at " + a);
            prev = h;
        }
        assertEquals(0.0, FirePillarMath.heightAt(FirePillarMath.LIFE_TICKS, full));
    }

    @Test
    void showDimensions() {
        assertTrue(FirePillarMath.HEIGHT >= 7.0 && FirePillarMath.HEIGHT <= 9.0, "7-9 blocks tall");
        double standSeconds = FirePillarMath.STAND_TICKS / 20.0;
        assertTrue(standSeconds >= 1.5 && standSeconds <= 2.0, "stands 1.5-2 s");
        assertTrue(FirePillarMath.RANGE >= 12 && FirePillarMath.RANGE <= 16);
        assertEquals(FirePillarMath.RISE_TICKS + FirePillarMath.STAND_TICKS + FirePillarMath.SINK_TICKS, FirePillarMath.LIFE_TICKS);
    }

    @Test
    void pulsesStartWhenStandingAndRepeatOnlyWhileStanding() {
        int pulses = 0;
        for (int a = 0; a < FirePillarMath.LIFE_TICKS; a++) {
            if (FirePillarMath.pulseDue(a)) {
                pulses++;
                assertTrue(a >= 1 && a < FirePillarMath.RISE_TICKS + FirePillarMath.STAND_TICKS);
            }
        }
        assertEquals(1, FirePillarMath.pulseDue(1) ? 1 : 0);
        assertEquals(1 + (FirePillarMath.RISE_TICKS + FirePillarMath.STAND_TICKS - 2) / FirePillarMath.PULSE_TICKS, pulses);
        assertTrue(pulses >= 3);
    }

    @Test
    void columnContainsWhatStandsInIt() {
        // axis at (0, 0); a 0.6 wide, 1.8 tall creature at the axis, 2.5 off axis, and 3 blocks off axis
        assertTrue(FirePillarMath.inColumn(0, 0, 0, 1.3, 8, -0.3, 0, -0.3, 0.3, 1.8, 0.3));
        assertTrue(FirePillarMath.inColumn(0, 0, 0, 1.3, 8, 1.0, 0, -0.3, 1.6, 1.8, 0.3), "box edge reaches the wall");
        assertFalse(FirePillarMath.inColumn(0, 0, 0, 1.3, 8, 2.7, 0, -0.3, 3.3, 1.8, 0.3), "3 blocks outside");
        // above the top of a column that has not risen yet
        assertFalse(FirePillarMath.inColumn(0, 0, 0, 1.3, 2, -0.3, 3, -0.3, 0.3, 4.8, 0.3));
        // below the ground
        assertFalse(FirePillarMath.inColumn(0, 0, 0, 1.3, 8, -0.3, -3, -0.3, 0.3, -0.5, 0.3));
    }

    @Test
    void pulseLiftsAndPushesOutAndHandlesTheAxis() {
        double[] v = FirePillarMath.pulse(1.0, 0.0, 0.75, 0.25, 0.0);
        assertEquals(0.25, v[0], 1e-9);
        assertEquals(0.75, v[1], 1e-9);
        assertEquals(0.0, v[2], 1e-9);
        double[] onAxis = FirePillarMath.pulse(0, 0, 0.75, 0.25, 0.0);
        assertEquals(0.0, onAxis[0]);
        assertEquals(0.75, onAxis[1], 1e-9);
        double[] resisted = FirePillarMath.pulse(1.0, 0.0, 0.75, 0.25, 1.0);
        assertEquals(0.0, resisted[1], 1e-9);
    }

    @Test
    void satellitesStandAtTheSidesNotOnTheMain() {
        double[] a = FirePillarMath.satelliteOffset(1, 0, 1);
        double[] b = FirePillarMath.satelliteOffset(2, 0, 1);
        assertEquals(FirePillarMath.SATELLITE_DISTANCE, Math.hypot(a[0], a[1]), 1e-9);
        assertEquals(FirePillarMath.SATELLITE_DISTANCE, Math.hypot(b[0], b[1]), 1e-9);
        assertTrue(a[0] * b[0] < 0, "on opposite sides of the line of sight");
        // the two do not stand inside each other's column
        assertTrue(Math.hypot(a[0] - b[0], a[1] - b[1]) > 2 * FirePillarMath.RADIUS);
        double[] degenerate = FirePillarMath.satelliteOffset(1, 0, 0);
        assertTrue(Double.isFinite(degenerate[0]) && Double.isFinite(degenerate[1]));
    }
}
