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
        //
        // Guards against the old bug reappearing "silently correct": the old formula
        // (px=-dz/len, pz=dx/len, y=0) ALSO happens to be unit-length and perpendicular to this
        // particular tangent, so those two checks alone cannot fail against it. It produces
        // (0, 0, 1) here. Because toCam has a non-zero Y component and the tangent is horizontal,
        // the true camera-facing perpendicular must tilt out of the horizontal plane (non-zero
        // Y) - something the old flat-band formula can never produce (it always returns y = 0).
        // We pin the exact expected vector (derived from cross(tangentUnit, toCam) normalized)
        // and explicitly assert it differs from the old formula's output.
        double[] tangent = {1, 0, 0};
        double[] toCam = {0, 2, 5};

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertEquals(1.0, length(perp), 1e-9, "must be a unit vector");
        assertEquals(0.0, dot(perp, tangent), 1e-9, "must be perpendicular to the segment");

        // Pin the actual camera-facing construction, not just generic validity.
        assertEquals(0.0, perp[0], 1e-9, "x component of cross(tangentUnit, toCam) normalized");
        assertEquals(-0.9284766908852594, perp[1], 1e-9, "must lean toward the camera's Y offset");
        assertEquals(0.3713906763541037, perp[2], 1e-9, "z component of cross(tangentUnit, toCam) normalized");

        double[] oldBuggyResult = oldHorizontalBandFormula(tangent);
        assertTrue(Math.abs(perp[1] - oldBuggyResult[1]) > 0.5,
                "old horizontal-band formula always returns y=0 and would pass this test's "
                        + "unit-length/perpendicular checks (it yields " + java.util.Arrays.toString(oldBuggyResult)
                        + ") - this assertion is what actually distinguishes the fix from the I-2 bug");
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
        // Guards against the same I-2 bug as above, with non-normalized inputs: the old formula
        // (px=-dz/len, pz=dx/len, y=0) also produces a unit vector perpendicular to this tangent
        // - (0, 0, 1) - so unit-length/perpendicular checks alone would pass against the bug.
        // The camera here sits along +Z while the tangent runs along +X, so the true
        // camera-facing perpendicular (cross(tangentUnit, toCam) normalized) points along -Y,
        // an axis the old flat horizontal-band formula can never produce (it always has y = 0).
        double[] tangent = {3, 0, 0}; // not unit length
        double[] toCam = {0, 0, 10}; // not unit length

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertEquals(1.0, length(perp), 1e-9);
        assertEquals(0.0, dot(perp, tangent), 1e-9);

        // Pin the actual camera-facing construction, not just generic validity.
        assertEquals(0.0, perp[0], 1e-9);
        assertEquals(-1.0, perp[1], 1e-9, "must point toward -Y, which the old y=0 formula could never produce");
        assertEquals(0.0, perp[2], 1e-9);

        double[] oldBuggyResult = oldHorizontalBandFormula(tangent);
        assertTrue(Math.abs(perp[1] - oldBuggyResult[1]) > 0.5,
                "old horizontal-band formula always returns y=0 (it yields "
                        + java.util.Arrays.toString(oldBuggyResult) + ") and would pass the checks above unmodified");
    }

    /**
     * Reproduces the pre-fix (I-2) horizontal-band formula, used only by these tests to prove
     * that the new assertions actually discriminate against it. Not a call into production code.
     */
    private static double[] oldHorizontalBandFormula(double[] tangent) {
        double len = Math.sqrt(tangent[0] * tangent[0] + tangent[2] * tangent[2]);
        if (len < 1e-6) {
            return new double[] {0, 0, 0};
        }
        return new double[] {-tangent[2] / len, 0, tangent[0] / len};
    }

    @Test
    void degenerateZeroTangentNeverProducesNaNOrZero() {
        double[] tangent = {0, 0, 0};
        double[] toCam = {1, 1, 1};

        double[] perp = RibbonMath.ribbonPerpendicular(tangent, toCam);

        assertTrue(length(perp) > 0.0);
        assertFalse(Double.isNaN(perp[0]) || Double.isNaN(perp[1]) || Double.isNaN(perp[2]));
    }

    @Test
    void intoFormWritesTheSameVectorIntoTheCallersBuffer() {
        double[][] tangents = {{1, 0, 0}, {0, 1, 0}, {0, 0, 2}, {1, 1, 1}, {0, 0, 0}};
        double[][] toCams = {{0, 0, 5}, {3, 0, 0}, {0, 0, 1}, {-2, 1, 4}, {1, 1, 1}};
        double[] out = new double[3];
        for (int i = 0; i < tangents.length; i++) {
            assertSame(out, RibbonMath.ribbonPerpendicularInto(tangents[i], toCams[i], out));
            assertArrayEquals(RibbonMath.ribbonPerpendicular(tangents[i], toCams[i]), out, 0.0);
        }
    }
}
