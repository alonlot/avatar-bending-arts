package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class CurlNoiseTest {

    @Test
    void sameSeedAndInputsAreDeterministic() {
        CurlNoise a = new CurlNoise(42L);
        CurlNoise b = new CurlNoise(42L);
        assertArrayEquals(a.sample(1.2, 3.4, 5.6, 0.0), b.sample(1.2, 3.4, 5.6, 0.0), 1e-9);
    }

    @Test
    void differentSeedsDiffer() {
        CurlNoise a = new CurlNoise(1L);
        CurlNoise b = new CurlNoise(2L);
        assertFalse(java.util.Arrays.equals(
                a.sample(1.2, 3.4, 5.6, 0.0), b.sample(1.2, 3.4, 5.6, 0.0)));
    }

    @Test
    void outputIsBoundedRegardlessOfInputMagnitude() {
        CurlNoise n = new CurlNoise(7L);
        for (double x = -50; x <= 50; x += 3.3) {
            double[] v = n.sample(x, x * 0.7, -x * 0.3, x * 0.1);
            for (double c : v) {
                assertTrue(Double.isFinite(c), "component must be finite");
                assertTrue(Math.abs(c) <= 4.0, "curl noise must stay bounded, got " + c);
            }
        }
    }

    @Test
    void driftsContinuouslyOverTime() {
        // Two samples one small time-step apart must not jump discontinuously - fire churns,
        // it does not teleport.
        CurlNoise n = new CurlNoise(3L);
        double[] a = n.sample(0.0, 1.0, 0.0, 0.0);
        double[] b = n.sample(0.0, 1.0, 0.0, 0.01);
        double dist = 0;
        for (int i = 0; i < 3; i++) dist += Math.pow(a[i] - b[i], 2);
        assertTrue(Math.sqrt(dist) < 1.0, "a 0.01 time step must not cause a large jump");
    }

    @Test
    void zeroInputProducesAFiniteVector() {
        double[] v = new CurlNoise(9L).sample(0, 0, 0, 0);
        assertEquals(3, v.length);
        for (double c : v) assertTrue(Double.isFinite(c));
    }

    /**
     * This is the test that should have existed from day one: it numerically estimates
     * div(v) = dvx/dx + dvy/dy + dvz/dz of sample() by central differences on sample() itself,
     * and asserts it stays near zero. A curl field is divergence-free by construction (equality
     * of mixed partials) - if each potential channel is not differentiated as the exact same
     * function in both of its two derivative slots, that identity breaks and divergence blows up,
     * which is exactly the bug this class previously had.
     *
     * <p>The outer step (0.15) is well above {@code EPSILON} (0.09), the step sample() uses for
     * its own internal derivatives - too small a gap here just re-measures sample()'s own
     * finite-difference noise instead of the field's real structure.
     *
     * <p>Tolerance chosen empirically: at these five points, with seed 42 and step 0.15, the
     * correctly-channelled field measures a maximum |divergence| of about 0.27. The tolerance
     * below (0.5) sits comfortably above that measured value while staying far under what the
     * old, incorrectly-channelled formula produces at the same points (roughly 1.0 to 3.5,
     * confirmed by temporarily restoring the old formula and re-running this test - it fails).
     */
    @Test
    void divergenceIsNearZero() {
        CurlNoise n = new CurlNoise(42L);
        double h = 0.15;
        double tolerance = 0.5;
        double[][] points = {
                {0.3, 0.7, 1.1},
                {2.0, -1.5, 0.4},
                {-3.2, 4.1, -2.7},
                {10.0, 0.0, 0.0},
                {1.0, 1.0, 1.0},
        };
        for (double[] p : points) {
            double divergence = divergenceAt(n, p[0], p[1], p[2], 0.0, h);
            assertTrue(Math.abs(divergence) < tolerance,
                    "divergence at (" + p[0] + ", " + p[1] + ", " + p[2] + ") was " + divergence
                            + ", expected magnitude under " + tolerance
                            + " - a curl field must be divergence-free");
        }
    }

    private static double divergenceAt(CurlNoise n, double x, double y, double z, double t, double h) {
        double dvxdx = (n.sample(x + h, y, z, t)[0] - n.sample(x - h, y, z, t)[0]) / (2 * h);
        double dvydy = (n.sample(x, y + h, z, t)[1] - n.sample(x, y - h, z, t)[1]) / (2 * h);
        double dvzdz = (n.sample(x, y, z + h, t)[2] - n.sample(x, y, z - h, t)[2]) / (2 * h);
        return dvxdx + dvydy + dvzdz;
    }
}
