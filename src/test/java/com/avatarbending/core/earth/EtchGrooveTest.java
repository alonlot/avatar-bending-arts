package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EtchGrooveTest {
    @Test
    void theGrooveStartsAtOneEndOfThePathAndEndsAtTheOther() {
        double[] a = EtchGroove.pointAt(0);
        double[] b = EtchGroove.pointAt(1);
        assertArrayEquals(new double[]{-0.36, 0.0}, a, 1e-9);
        assertArrayEquals(new double[]{0.0, -0.36}, b, 1e-9);
        assertArrayEquals(a, EtchGroove.pointAt(-3), 1e-9);
        assertArrayEquals(b, EtchGroove.pointAt(7), 1e-9);
        assertArrayEquals(a, EtchGroove.pointAt(Double.NaN), 1e-9);
    }

    @Test
    void theGrooveDrawsItselfInOverHalfASecond() {
        assertEquals(10, EtchGroove.DRAW_TICKS);
        assertEquals(0.0, EtchGroove.drawn(0), 1e-9);
        assertEquals(0.5, EtchGroove.drawn(5), 1e-9);
        assertEquals(1.0, EtchGroove.drawn(10), 1e-9);
        assertEquals(1.0, EtchGroove.drawn(99), 1e-9);
    }

    @Test
    void successiveTicksCoverTheWholePathWithoutGapsAndStayOnTheStone() {
        double[] last = EtchGroove.pointAt(0);
        double covered = 0;
        for (int k = 0; k < EtchGroove.DRAW_TICKS; k++) {
            List<double[]> s = EtchGroove.samples(EtchGroove.drawn(k), EtchGroove.drawn(k + 1), 0.07);
            assertFalse(s.isEmpty());
            assertTrue(Math.hypot(s.get(0)[0] - last[0], s.get(0)[1] - last[1]) < 1e-9, "a tick starts where the last ended");
            for (double[] p : s) {
                assertTrue(Math.abs(p[0]) <= 0.5 && Math.abs(p[1]) <= 0.5, "inside the block face");
            }
            last = s.get(s.size() - 1);
            covered += (EtchGroove.drawn(k + 1) - EtchGroove.drawn(k)) * EtchGroove.length();
        }
        assertEquals(EtchGroove.length(), covered, 1e-9);
        assertArrayEquals(EtchGroove.pointAt(1), last, 1e-9);
    }

    @Test
    void thePathIsAContinuousLineOfReasonableLength() {
        assertTrue(EtchGroove.length() > 1.5 && EtchGroove.length() < 5.0, "was " + EtchGroove.length());
        double[] prev = EtchGroove.pointAt(0);
        for (int i = 1; i <= 200; i++) {
            double[] p = EtchGroove.pointAt(i / 200.0);
            assertTrue(Math.hypot(p[0] - prev[0], p[1] - prev[1]) < 0.05, "no jumps");
            prev = p;
        }
    }

    @Test
    void faceMappingUsesThePlaneOfTheFace() {
        assertArrayEquals(new double[]{0.2, 0, 0.3}, EtchGroove.toWorld(0.2, 0.3, 0, 1, 0), 1e-9);
        assertArrayEquals(new double[]{0.2, 0.3, 0}, EtchGroove.toWorld(0.2, 0.3, 0, 0, -1), 1e-9);
        assertArrayEquals(new double[]{0, 0.3, 0.2}, EtchGroove.toWorld(0.2, 0.3, 1, 0, 0), 1e-9);
    }
}
