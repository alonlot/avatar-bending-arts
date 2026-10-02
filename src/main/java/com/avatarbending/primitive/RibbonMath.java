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
        return ribbonPerpendicularInto(tangent, toCam, new double[3]);
    }

    /**
     * Allocation-free form of {@link #ribbonPerpendicular}: writes the unit perpendicular into
     * {@code out} and returns it (Plan 1D task F4 - called for every ribbon vertex every frame).
     */
    public static double[] ribbonPerpendicularInto(double[] tangent, double[] toCam, double[] out) {
        double tanLen = Math.sqrt(tangent[0] * tangent[0] + tangent[1] * tangent[1] + tangent[2] * tangent[2]);
        if (tanLen < 1e-9) {
            // Degenerate segment (start == end) - nothing sensible to return, but never NaN/zero.
            return set(out, 1, 0, 0);
        }
        double tx = tangent[0] / tanLen, ty = tangent[1] / tanLen, tz = tangent[2] / tanLen;

        // tangent x toCam
        double cx = ty * toCam[2] - tz * toCam[1];
        double cy = tz * toCam[0] - tx * toCam[2];
        double cz = tx * toCam[1] - ty * toCam[0];
        double len = Math.sqrt(cx * cx + cy * cy + cz * cz);
        if (len > 1e-6) {
            return set(out, cx / len, cy / len, cz / len);
        }

        // Degenerate: tangent is (near) parallel to the vector to the camera - looking almost
        // straight up/down a fire whip that travels along the camera's own look vector, for
        // example. tangent x toCam is then ~zero regardless of camera distance, so fall back to
        // any vector perpendicular to tangent. Cross with whichever world axis is least aligned
        // with tangent, so this fallback cross product isn't itself degenerate.
        double ax, ay, az;
        if (Math.abs(ty) < 0.9) { ax = 0; ay = 1; az = 0; } else { ax = 1; ay = 0; az = 0; }
        double fx = ty * az - tz * ay;
        double fy = tz * ax - tx * az;
        double fz = tx * ay - ty * ax;
        double flen = Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (flen > 1e-6) {
            return set(out, fx / flen, fy / flen, fz / flen);
        }

        // Should be unreachable given the axis choice above, but never NaN/zero regardless.
        return set(out, 1, 0, 0);
    }

    private static double[] set(double[] out, double x, double y, double z) {
        out[0] = x;
        out[1] = y;
        out[2] = z;
        return out;
    }
}
