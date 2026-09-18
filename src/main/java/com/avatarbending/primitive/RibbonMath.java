package com.avatarbending.primitive;

/**
 * Pure vector maths for building a camera-facing ribbon strip (master spec section 6, Layer 2).
 * No Minecraft types, so the perpendicular-direction logic is unit-testable without a game.
 */
public final class RibbonMath {

    private RibbonMath() {}

    /**
     * The perpendicular direction a ribbon segment's two edges should offset along, so the strip
     * always faces the camera instead of lying flat in a fixed plane (I-2 review finding).
     *
     * @param tangent the segment's direction of travel (need not be normalized, must be non-zero)
     * @param toCam   vector from the segment's center point to the camera (need not be normalized)
     * @return a unit vector perpendicular to {@code tangent}, chosen to face the camera
     */
    public static double[] ribbonPerpendicular(double[] tangent, double[] toCam) {
        double tanLen = length(tangent);
        if (tanLen < 1e-9) {
            // Degenerate segment (start == end) - nothing sensible to return, but never NaN/zero.
            return new double[] {1, 0, 0};
        }
        double[] tangentUnit = { tangent[0] / tanLen, tangent[1] / tanLen, tangent[2] / tanLen };

        double[] cross = cross(tangentUnit, toCam);
        double len = length(cross);
        if (len > 1e-6) {
            return new double[] { cross[0] / len, cross[1] / len, cross[2] / len };
        }

        // Degenerate: tangent is (near) parallel to the vector to the camera - looking almost
        // straight up/down a fire whip that travels along the camera's own look vector, for
        // example. tangent x toCam is then ~zero regardless of camera distance, so fall back to
        // any vector perpendicular to tangent. Cross with whichever world axis is least aligned
        // with tangent, so this fallback cross product isn't itself degenerate.
        double[] axis = Math.abs(tangentUnit[1]) < 0.9 ? new double[] {0, 1, 0} : new double[] {1, 0, 0};
        double[] fallback = cross(tangentUnit, axis);
        double flen = length(fallback);
        if (flen > 1e-6) {
            return new double[] { fallback[0] / flen, fallback[1] / flen, fallback[2] / flen };
        }

        // Should be unreachable given the axis choice above, but never NaN/zero regardless.
        return new double[] {1, 0, 0};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]
        };
    }

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }
}
