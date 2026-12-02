package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DustCloudLookMathTest {

    @Test
    void theCloudIsOnlyAThinHazeNearTheBender() {
        assertEquals(DustCloudLookMath.HAZE, DustCloudLookMath.density(0.5, 2.0, 3.4), 1e-9);
        assertEquals(DustCloudLookMath.HAZE, DustCloudLookMath.density(2.0, 2.0, 3.4), 1e-9);
        assertEquals(1.0, DustCloudLookMath.density(3.4, 2.0, 3.4), 1e-9);
        assertEquals(1.0, DustCloudLookMath.density(9, 2.0, 3.4), 1e-9);
    }

    @Test
    void densityRisesSmoothlyWithDistance() {
        double prev = 0;
        for (double d = 0; d <= 5; d += 0.25) {
            double v = DustCloudLookMath.density(d, 2.0, 3.4);
            assertTrue(v >= prev - 1e-12, "never thins out going away from the bender at " + d);
            prev = v;
        }
    }

    @Test
    void theCloudThinsAroundACreatureInsideToo() {
        assertTrue(DustCloudLookMath.density(5.0, 0.5) < 0.2, "far from the bender but on top of a husk: haze");
        assertEquals(1.0, DustCloudLookMath.density(5.0, 6.0), 1e-9);
        assertTrue(DustCloudLookMath.density(0.5, 6.0) < 0.2, "on top of the bender: haze");
    }

    @Test
    void theCloudThinsOutOverItsLastSeconds() {
        assertEquals(1f, DustCloudLookMath.fade(160), 1e-6);
        assertEquals(1f, DustCloudLookMath.fade(DustCloudLookMath.THIN_OUT_TICKS), 1e-6);
        assertTrue(DustCloudLookMath.fade(30) < 0.6f && DustCloudLookMath.fade(30) > 0.4f);
        assertEquals(0f, DustCloudLookMath.fade(0), 1e-6);
        assertEquals(0f, DustCloudLookMath.fade(-3), 1e-6);
    }

    @Test
    void puffsDriftAwayFromTheBender() {
        double[] d = DustCloudLookMath.outward(1, 1, 4, 5);
        assertEquals(0.6, d[0], 1e-9);
        assertEquals(0.8, d[1], 1e-9);
        double[] none = DustCloudLookMath.outward(2, 2, 2, 2);
        assertEquals(0, none[0], 0);
        assertEquals(0, none[1], 0);
    }

    @Test
    void theStormsGritFliesAlongTheTangent() {
        for (double a = 0; a < 6.3; a += 0.4) {
            double[] t = DustCloudLookMath.tangent(a);
            double radialDot = t[0] * Math.cos(a) + t[1] * Math.sin(a);
            assertEquals(0, radialDot, 1e-9, "perpendicular to the radius");
            assertEquals(1, Math.hypot(t[0], t[1]), 1e-9);
        }
        double[] t0 = DustCloudLookMath.tangent(0);
        assertEquals(1.0, t0[1], 1e-9, "counter-clockwise from above: at angle 0 the grit moves along +z");
        assertEquals(0.55, DustCloudLookMath.tangentialSpeed(2.5, 0.22), 1e-9);
    }

    @Test
    void dustStepPillarsAreSlimStalksWithAFootPlateJustWiderThanThem() {
        assertTrue(DustCloudLookMath.PILLAR_WIDTH <= 0.15f, "a slim column, not a block");
        assertTrue(DustCloudLookMath.PILLAR_CAP > DustCloudLookMath.PILLAR_WIDTH);
        assertTrue(DustCloudLookMath.PILLAR_CAP < 0.4f, "the plate under a foot stays small");
        assertTrue(DustCloudLookMath.PILLAR_CAP_THICK > 0f && DustCloudLookMath.PILLAR_CAP_THICK < 0.15f);
    }
}
