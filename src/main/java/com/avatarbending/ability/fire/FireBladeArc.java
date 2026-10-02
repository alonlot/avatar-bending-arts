package com.avatarbending.ability.fire;

/**
 * The pure geometry of Fire Blade's L slash: the swept-arc hit test, and the crescent the VFX
 * draws so that what is drawn is what hurts. Plain {@code double[3]} vectors, no Minecraft types,
 * so every edge case is JUnit-testable ({@code FireBladeArcTest}).
 *
 * <h2>The hit test</h2>
 * {@link #inArc} takes the target's bounding box, not its position: it finds the point of the box
 * nearest the eye and tests THAT. Range is the eye-to-box distance (so a wide or tall mob whose
 * near face is in reach is hit even though its centre is not), and the sweep is judged in the
 * look's own frame as a horizontal (yaw) and a vertical (pitch) difference - an elliptical sector,
 * wide sideways and shallow up and down, like a crescent arm slash. Testing the box (the plan's
 * draft tested the feet) also means a tall target standing close, whose feet are steeply below
 * the eye, is not missed.
 *
 * <h2>The crescent</h2>
 * {@link #crescentLocal} is a quadratic curve in the caster's local frame (right, up, forward)
 * from low-right to high-left that bulges away from the caster - pose reference FA-2's "crescent of
 * fire sweeping from low to high". {@link #frame} gives the local right/up axes for any look.
 */
public final class FireBladeArc {

    /** Distance the crescent is drawn at (its ends are about 0.9 of this from the eye). */
    public static final double CRESCENT_REACH = 3.4;

    private static final double EPS = 1e-9;

    private FireBladeArc() {}

    /**
     * Whether the box {@code boxMin..boxMax} is within the slash.
     *
     * @param eye              the caster's eye
     * @param look             the look direction (any non-zero length)
     * @param range            maximum eye-to-box distance, inclusive
     * @param yawHalfDegrees   maximum horizontal angle between the look and the nearest point
     * @param pitchHalfDegrees maximum vertical angle between the look and the nearest point
     * @return false for any non-finite input or a zero look. A box containing the eye is always hit
     *         (the target is in the caster's face). A look straight up or down has no horizontal
     *         heading, so only the pitch test applies.
     */
    public static boolean inArc(double[] eye, double[] look, double[] boxMin, double[] boxMax,
                                double range, double yawHalfDegrees, double pitchHalfDegrees) {
        if (!finite(eye) || !finite(look) || !finite(boxMin) || !finite(boxMax)
                || !Double.isFinite(range) || !Double.isFinite(yawHalfDegrees)
                || !Double.isFinite(pitchHalfDegrees)) {
            return false;
        }
        if (Math.sqrt(look[0] * look[0] + look[1] * look[1] + look[2] * look[2]) < EPS) return false;

        // The point of the box nearest the eye.
        double dx = clamp(eye[0], boxMin[0], boxMax[0]) - eye[0];
        double dy = clamp(eye[1], boxMin[1], boxMax[1]) - eye[1];
        double dz = clamp(eye[2], boxMin[2], boxMax[2]) - eye[2];
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist < EPS) return true;
        if (dist > range) return false;

        double dHorizontal = Math.hypot(dx, dz);
        double lHorizontal = Math.hypot(look[0], look[2]);

        double pitchDiff = Math.abs(Math.toDegrees(Math.atan2(dy, dHorizontal))
                - Math.toDegrees(Math.atan2(look[1], lHorizontal)));
        if (pitchDiff > pitchHalfDegrees) return false;

        // No horizontal heading to compare when either vector is vertical.
        if (lHorizontal < EPS || dHorizontal < EPS) return true;
        double yawDiff = Math.toDegrees(Math.atan2(-dx, dz)) - Math.toDegrees(Math.atan2(-look[0], look[2]));
        yawDiff = Math.abs(((yawDiff + 540.0) % 360.0) - 180.0); // wrapped to [0, 180]
        return yawDiff <= yawHalfDegrees;
    }

    /**
     * The caster's local right and up axes for a look direction: {@code {right, up}}, each a unit
     * vector, perpendicular to the look and to each other. Right is the horizontal perpendicular
     * (facing +Z, right is -X, as in Minecraft); up is {@code right x look}, which stays near
     * world up for any pitch. A vertical look falls back to a right of -X.
     */
    public static double[][] frame(double[] look) {
        double len = Math.sqrt(look[0] * look[0] + look[1] * look[1] + look[2] * look[2]);
        double lx = look[0] / len, ly = look[1] / len, lz = look[2] / len;
        double h = Math.hypot(lx, lz);
        double[] right = h < 1e-6 ? new double[] {-1, 0, 0} : new double[] {-lz / h, 0, lx / h};
        double[] up = {
                right[1] * lz - right[2] * ly,
                right[2] * lx - right[0] * lz,
                right[0] * ly - right[1] * lx};
        return new double[][] {right, up};
    }

    /**
     * {@code n} points of the slash crescent in the local frame {@code {right, up, forward}},
     * running from low-right to high-left, bulging forward. {@code reach} scales the whole curve.
     */
    public static double[][] crescentLocal(double reach, int n) {
        if (n < 2) throw new IllegalArgumentException("n < 2");
        // Quadratic Bezier through low-right, a forward-bulged control point and high-left.
        double[] p0 = {0.62, -0.30, 0.55};
        double[] c = {0.00, 0.15, 1.05};
        double[] p2 = {-0.62, 0.30, 0.55};
        double[][] out = new double[n][3];
        for (int i = 0; i < n; i++) {
            double t = i / (double) (n - 1);
            double a = (1 - t) * (1 - t), b = 2 * (1 - t) * t, d = t * t;
            for (int k = 0; k < 3; k++) out[i][k] = reach * (a * p0[k] + b * c[k] + d * p2[k]);
        }
        return out;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static boolean finite(double[] v) {
        return v != null && v.length == 3 && Double.isFinite(v[0]) && Double.isFinite(v[1])
                && Double.isFinite(v[2]);
    }
}
