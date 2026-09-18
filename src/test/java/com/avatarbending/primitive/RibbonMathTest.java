package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RibbonMathTest {

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    @Test
    void isUnitLengthAndPerpendicularToTangent_lookingRoughlyLevel() {
        // A whip travelling along +X, viewed from off to the side and slightly above - the
        // "looking roughly level" case from the I-2 finding, where the old horizontal-plane
        // perpendicular collapsed to a near-zero-width band because the camera sat almost inside
        // that plane.
        double[] tangent = {1, 0, 0};
        double[] toCam = {0, 2, 5};

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertEquals(1.0, length(perp), 1e-9, "must be a unit vector");
        assertEquals(0.0, dot(perp, tangent), 1e-9, "must be perpendicular to the segment");
    }

    @Test
    void staysFiniteAndPerpendicular_lookingStraightUp() {
        // The literal zero-width case the finding calls out: a segment running straight up/down,
        // viewed from straight below/above, so dx == dz == 0 in the old horizontal-only formula.
        double[] tangent = {0, 1, 0};
        double[] toCam = {0, 5, 0}; // camera directly along the tangent -> degenerate cross product

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertEquals(1.0, length(perp), 1e-9, "fallback must still be a unit vector");
        assertEquals(0.0, dot(perp, tangent), 1e-9, "fallback must still be perpendicular to the segment");
        assertFalse(Double.isNaN(perp[0]) || Double.isNaN(perp[1]) || Double.isNaN(perp[2]));
    }

    @Test
    void handlesNonNormalizedInputVectors() {
        double[] tangent = {3, 0, 0}; // not unit length
        double[] toCam = {0, 0, 10}; // not unit length

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertEquals(1.0, length(perp), 1e-9);
        assertEquals(0.0, dot(perp, tangent), 1e-9);
    }

    @Test
    void degenerateZeroTangentNeverProducesNaNOrZero() {
        double[] tangent = {0, 0, 0};
        double[] toCam = {1, 1, 1};

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertTrue(length(perp) > 0.0);
        assertFalse(Double.isNaN(perp[0]) || Double.isNaN(perp[1]) || Double.isNaN(perp[2]));
    }
}
