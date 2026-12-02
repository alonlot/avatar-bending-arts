package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CableSagTest {
    @Test
    void endsStayOnTheHandAndTheAnchor() {
        double[] p = CableSag.points(new double[] {0, 2, 0}, new double[] {10, 5, -4}, 15, 0.5);
        assertEquals(15 * 3, p.length);
        assertArrayEquals(new double[] {0, 2, 0}, new double[] {p[0], p[1], p[2]}, 1e-9);
        assertArrayEquals(new double[] {10, 5, -4}, new double[] {p[42], p[43], p[44]}, 1e-9);
    }

    @Test
    void theMiddleSagsByTheGivenDepthBelowTheStraightLine() {
        double[] p = CableSag.points(new double[] {0, 0, 0}, new double[] {8, 0, 0}, 9, 0.4);
        assertEquals(-0.4, p[4 * 3 + 1], 1e-9);
        assertEquals(4.0, p[4 * 3], 1e-9);
        for (int i = 0; i < 9; i++) assertTrue(p[i * 3 + 1] <= 1e-12, "never above the line");
    }

    @Test
    void noSagIsAStraightLineAndBadInputIsSafe() {
        double[] p = CableSag.points(new double[] {0, 0, 0}, new double[] {4, 4, 4}, 5, 0);
        assertEquals(2.0, p[2 * 3 + 1], 1e-9);
        assertEquals(6, CableSag.points(new double[] {0, 0, 0}, new double[] {1, 1, 1}, 0, Double.NaN).length);
    }

    @Test
    void sagGrowsWithLengthIsCappedAndVanishesWhenTaut() {
        assertTrue(CableSag.sag(20, 1) > CableSag.sag(5, 1));
        assertEquals(CableSag.MAX_SAG, CableSag.sag(500, 1), 1e-9);
        assertEquals(0, CableSag.sag(20, 0), 1e-9);
        assertEquals(0, CableSag.sag(Double.NaN, 1));
    }

    @Test
    void theCableReadsAboutTwoToThreePixelsWideAtAnyDistance() {
        double fov = 70, h = 1080;
        for (double d : new double[] {4, 12, 24}) {
            double hw = CableSag.halfWidth(2.6, d, fov, h, 0.0);
            double px = 2 * hw / (2 * d * Math.tan(Math.toRadians(fov) / 2) / h);
            assertEquals(2.6, px, 1e-6);
        }
        assertEquals(0.012, CableSag.halfWidth(2.6, 0.5, 70, 1080, 0.012), 1e-9, "never thinner than the floor");
    }
}
