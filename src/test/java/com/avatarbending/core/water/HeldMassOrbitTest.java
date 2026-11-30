package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeldMassOrbitTest {
    private static double dist(double[] a, double[] b) {
        double dx = a[0] - b[0], dy = a[1] - b[1], dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    @Test
    void theMassHangsBesideTheLeadHandNotFarAhead() {
        for (float size : new float[] {0.75f, 1.25f, 2.5f}) {
            double r = HeldMassOrbit.bodyRadius(size);
            for (int tick = 0; tick < 200; tick += 7) {
                for (double yaw : new double[] {0, 37, 90, 180, -135}) {
                    double[] c = HeldMassOrbit.centre(yaw, true, tick, r);
                    double[] shoulder = HeldMassOrbit.leadShoulder(yaw, true);
                    double d = dist(c, shoulder);
                    assertTrue(d >= 0.55 && d <= 0.95 + 0.6 * r,
                            "size " + size + " yaw " + yaw + " tick " + tick + ": " + d + " from the lead shoulder");
                    double horizontal = Math.hypot(c[0], c[2]);
                    assertTrue(horizontal < 1.25 + r, "never parked far ahead: " + horizontal);
                    assertTrue(c[1] > 1.0 && c[1] < 1.3, "chest height: " + c[1]);
                }
            }
        }
    }

    @Test
    void itSitsForwardAndOnTheLeadSide() {
        // yaw 0 looks along +Z; the right hand is toward -X.
        double[] right = HeldMassOrbit.centre(0, true, 0, 0.3);
        assertTrue(right[2] > 0.4, "forward of the chest");
        assertTrue(right[0] < -0.4, "on the right (lead) side");
        double[] left = HeldMassOrbit.centre(0, false, 0, 0.3);
        assertTrue(left[0] > 0.4, "a left-handed bender holds it on the left");
        assertEquals(right[2], left[2], 1e-9, "mirrored");
        // yaw 90 looks along -X; the right hand is toward -Z.
        double[] turned = HeldMassOrbit.centre(90, true, 0, 0.3);
        assertTrue(turned[0] < -0.4 && turned[2] < -0.4, "it turns with the bender");
    }

    @Test
    void itDriftsSlowlyRoundASmallLoopAndBobs() {
        double[] a = HeldMassOrbit.centre(0, true, 0, 0.3);
        double maxStep = 0;
        double minY = 9, maxY = -9;
        double maxDrift = 0;
        double[] prev = a;
        for (double t = 0.5; t < 200; t += 0.5) {
            double[] c = HeldMassOrbit.centre(0, true, t, 0.3);
            maxStep = Math.max(maxStep, dist(c, prev));
            maxDrift = Math.max(maxDrift, dist(c, a));
            minY = Math.min(minY, c[1]);
            maxY = Math.max(maxY, c[1]);
            prev = c;
        }
        assertTrue(maxDrift > 0.15, "it visibly moves round its loop: " + maxDrift);
        assertTrue(maxDrift < 0.45, "but stays by the hand: " + maxDrift);
        assertTrue(maxStep < 0.04, "slowly (per half tick): " + maxStep);
        assertTrue(maxY - minY > 0.08, "and bobs");
    }

    @Test
    void badInputsStayFinite() {
        double[] c = HeldMassOrbit.centre(Double.NaN, true, Double.POSITIVE_INFINITY, Double.NaN);
        for (double v : c) assertTrue(Double.isFinite(v));
        assertEquals(0.3, HeldMassOrbit.bodyRadius(Float.NaN), 1e-9);
        assertEquals(0.05, HeldMassOrbit.bodyRadius(0f), 1e-9);
    }
}
