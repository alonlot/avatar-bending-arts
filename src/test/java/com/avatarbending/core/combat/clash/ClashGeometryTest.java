package com.avatarbending.core.combat.clash;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClashGeometryTest {
    private static double[] v(double x, double y, double z) { return new double[]{x, y, z}; }

    @Test
    void crossingSegmentsAreAtDistanceZero() {
        assertEquals(0.0, ClashGeometry.segmentDistanceSq(v(-1, 0, 0), v(1, 0, 0), v(0, -1, 0), v(0, 1, 0)), 1e-12);
    }

    @Test
    void parallelSegmentsKeepTheirGap() {
        assertEquals(4.0, ClashGeometry.segmentDistanceSq(v(0, 0, 0), v(5, 0, 0), v(0, 2, 0), v(5, 2, 0)), 1e-9);
    }

    @Test
    void pointsAreHandled() {
        assertEquals(9.0, ClashGeometry.segmentDistanceSq(v(0, 0, 0), v(0, 0, 0), v(3, 0, 0), v(3, 0, 0)), 1e-9);
        assertEquals(1.0, ClashGeometry.segmentDistanceSq(v(0, 0, 0), v(0, 0, 0), v(-1, 1, 0), v(1, 1, 0)), 1e-9);
        assertEquals(1.0, ClashGeometry.segmentDistanceSq(v(-1, 1, 0), v(1, 1, 0), v(0, 0, 0), v(0, 0, 0)), 1e-9);
    }

    @Test
    void twoFastShotsThatPassedThroughEachOtherInOneTickStillTouch() {
        // Head-on at 3 blocks a tick: the end points are 4 apart, the swept segments cross.
        assertTrue(ClashGeometry.touch(v(0, 0, 0), v(3, 0, 0), 0.3, v(4.5, 0, 0), v(1.5, 0, 0), 0.3));
        assertTrue(ClashGeometry.touch(v(0, 0, 0), v(3, 0, 0), 0.3, v(3.5, 0, 0), v(-0.5, 0, 0), 0.3));
    }

    @Test
    void separatedBodiesDoNotTouch() {
        assertFalse(ClashGeometry.touch(v(0, 0, 0), v(1, 0, 0), 0.3, v(0, 2, 0), v(1, 2, 0), 0.3));
        assertTrue(ClashGeometry.touch(v(0, 0, 0), v(1, 0, 0), 1.0, v(0, 2, 0), v(1, 2, 0), 1.0));
    }

    @Test
    void meetingPointIsTheMidPoint() {
        double[] m = ClashGeometry.meetingPoint(v(0, 0, 0), v(2, 4, 6));
        assertEquals(1.0, m[0]);
        assertEquals(2.0, m[1]);
        assertEquals(3.0, m[2]);
    }
}
