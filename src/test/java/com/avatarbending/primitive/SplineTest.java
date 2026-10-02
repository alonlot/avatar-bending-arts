package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SplineTest {

    private static final List<double[]> POINTS = List.of(
            new double[]{0, 0, 0},
            new double[]{1, 1, 0},
            new double[]{2, 0, 0},
            new double[]{3, 1, 0});

    @Test
    void passesThroughEveryControlPointAtItsOwnParameter() {
        Spline s = new Spline(POINTS);
        double[] start = s.pointAt(0f);
        assertArrayEquals(new double[]{0, 0, 0}, start, 1e-6);
        double[] end = s.pointAt(1f);
        assertArrayEquals(new double[]{3, 1, 0}, end, 1e-6);
    }

    @Test
    void isContinuousBetweenControlPoints() {
        Spline s = new Spline(POINTS);
        double[] a = s.pointAt(0.499f);
        double[] b = s.pointAt(0.501f);
        double dist = Math.sqrt(Math.pow(a[0]-b[0],2) + Math.pow(a[1]-b[1],2) + Math.pow(a[2]-b[2],2));
        assertTrue(dist < 0.05, "a tiny t step must not jump");
    }

    @Test
    void tParameterIsClamped() {
        Spline s = new Spline(POINTS);
        assertArrayEquals(s.pointAt(0f), s.pointAt(-1f), 1e-6);
        assertArrayEquals(s.pointAt(1f), s.pointAt(2f), 1e-6);
    }

    @Test
    void widthTapersToZeroAtBothEnds() {
        Spline s = new Spline(POINTS);
        assertEquals(0.0, s.widthAt(0f, 1.0), 1e-6);
        assertEquals(0.0, s.widthAt(1f, 1.0), 1e-6);
        assertTrue(s.widthAt(0.5f, 1.0) > 0.5, "the middle of the ribbon should be near full width");
    }

    @Test
    void widthNeverExceedsMax() {
        Spline s = new Spline(POINTS);
        for (float t = 0f; t <= 1f; t += 0.05f) {
            assertTrue(s.widthAt(t, 2.0) <= 2.0 + 1e-9);
        }
    }

    @Test
    void twoPointsStillWorks() {
        Spline s = new Spline(List.of(new double[]{0,0,0}, new double[]{4,0,0}));
        assertArrayEquals(new double[]{0,0,0}, s.pointAt(0f), 1e-6);
        assertArrayEquals(new double[]{4,0,0}, s.pointAt(1f), 1e-6);
    }

    @Test
    void pointAtIntoAnOutArrayMatchesTheAllocatingForm() {
        Spline s = new Spline(POINTS);
        double[] out = new double[3];
        for (int i = 0; i <= 20; i++) {
            float t = i / 20f;
            assertSame(out, s.pointAt(t, out));
            assertArrayEquals(s.pointAt(t), out, 0.0, "t=" + t);
        }
    }
}
