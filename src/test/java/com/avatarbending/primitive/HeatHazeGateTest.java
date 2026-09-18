package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 1B amendment G: heat haze must use the source's position (distance + frustum gate). */
class HeatHazeGateTest {

    private static final double[] CAM = {100, 70, -20};
    private static final double[] FORWARD = {0, 0, 1}; // looking +Z
    /** 70 degree vertical FOV on a 16:9 window. */
    private static final double HALF = HeatHazeGate.coneHalfAngle(70, 16 / 9.0);

    private static double[] at(double dx, double dy, double dz) {
        return new double[] {CAM[0] + dx, CAM[1] + dy, CAM[2] + dz};
    }

    @Test
    void aSourceInFrontAndInRangeCounts() {
        float w = HeatHazeGate.weight(CAM, FORWARD, at(0, 0, 10), HALF);
        assertTrue(w > 0.5f && w <= 1f, "w=" + w);
    }

    @Test
    void aSourceBeyondTheMaxDistanceIsIgnored() {
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, at(0, 0, HeatHazeGate.MAX_DISTANCE + 0.5), HALF));
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, at(0, 0, 200), HALF));
    }

    @Test
    void aSourceBehindTheCameraIsIgnored() {
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, at(0, 0, -10), HALF));
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, at(10, 0, -1), HALF), "behind and to the side");
    }

    @Test
    void theFrustumEdgeIsRespectedIncludingTheHazeMargin() {
        double d = 20;
        double margin = Math.asin(HeatHazeGate.SOURCE_RADIUS / d);
        double inside = HALF + margin - Math.toRadians(1);
        double outside = HALF + margin + Math.toRadians(1);
        double[] in = at(Math.sin(inside) * d, 0, Math.cos(inside) * d);
        double[] out = at(Math.sin(outside) * d, 0, Math.cos(outside) * d);
        assertTrue(HeatHazeGate.weight(CAM, FORWARD, in, HALF) > 0f, "just inside the edge");
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, out, HALF), "just outside the edge");
    }

    @Test
    void aSourceAtTheCameraAlwaysCountsFully() {
        // Standing in the fire: the source is below/behind the view axis but surrounds the view.
        assertEquals(1f, HeatHazeGate.weight(CAM, FORWARD, at(0, -1.5, -1), HALF));
    }

    @Test
    void weightFallsOffWithDistanceAndReachesZeroAtTheCutoff() {
        float prev = 2f;
        for (double d = HeatHazeGate.NEAR_RADIUS; d <= HeatHazeGate.MAX_DISTANCE; d += 1) {
            float w = HeatHazeGate.weight(CAM, FORWARD, at(0, 0, d), HALF);
            assertTrue(w <= prev, "monotonic at d=" + d);
            prev = w;
        }
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, at(0, 0, HeatHazeGate.MAX_DISTANCE), HALF), 1e-6,
                "continuous at the cutoff: no pop when a source crosses it");
    }

    @Test
    void coneHalfAngleCoversTheWholeScreenDiagonal() {
        double vHalf = Math.toRadians(35);
        assertTrue(HALF > vHalf, "wider than the vertical half-FOV");
        assertTrue(HALF < Math.PI / 2, "but still excludes everything behind the camera");
        // the frustum corner direction (tan components) lies exactly on the cone
        double t = Math.tan(vHalf);
        double corner = Math.atan(Math.sqrt(t * t + t * t * (16 / 9.0) * (16 / 9.0)));
        assertEquals(corner, HALF, 1e-9);
    }

    @Test
    void sustainedContributionConvergesToTheIntensity() {
        float x = 0f;
        for (int tick = 0; tick < 400; tick++) {
            x += HeatHazeGate.sustainedPerTick(0.4f);
            x *= HeatHazeGate.DECAY_PER_TICK;
        }
        // measured after the decay: steady state is intensity * decay
        assertEquals(0.4f * HeatHazeGate.DECAY_PER_TICK, x, 1e-4f,
                "re-marking a held heat source every tick must not ratchet up to the cap");
    }

    @Test
    void nonFiniteOrZeroInputsNeverProduceNaN() {
        assertEquals(1f, HeatHazeGate.weight(CAM, FORWARD, CAM.clone(), HALF), "a source exactly at the camera");
        assertEquals(0f, HeatHazeGate.weight(CAM, FORWARD, new double[] {Double.NaN, 0, 0}, HALF));
    }
}
