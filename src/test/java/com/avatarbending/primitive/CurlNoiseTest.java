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
}
