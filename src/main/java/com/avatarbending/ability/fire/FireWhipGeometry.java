package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;

/**
 * The pure geometry of Fire Whip: where a lash leaves the caster, how the barrage fans out, the
 * curve a lash is drawn along, and the hit test against that SAME curve (so what is drawn is what
 * hurts, as for Fire Blade's crescent). Plain {@code double[3]} vectors, no Minecraft types, so
 * every edge case is JUnit-testable ({@code FireWhipGeometryTest}).
 *
 * <p>The plan's draft hit-tested {@code new AABB(base, tip).inflate(0.6)}: for a diagonal lash that
 * box is a huge slab, so it hurt creatures metres from the lash. {@link #arcTouchesBox} instead
 * sweeps every segment of the lash polyline against the creature's box inflated by the hit radius.
 */
public final class FireWhipGeometry {

    private static final double EPS = 1e-9;

    private FireWhipGeometry() {}

    /**
     * The point the lash leaves the caster: the eye moved {@link FireWhipCurve#SHOULDER_RIGHT} to
     * the caster's right (horizontally, as Minecraft's right: facing +Z it is -X) and
     * {@link FireWhipCurve#SHOULDER_DOWN} down - "a big circular arc from the shoulder". A vertical
     * or zero look falls back to a right of -X.
     */
    public static double[] shoulder(double[] eye, double[] look) {
        double[] right = rightOf(look);
        return new double[] {
                eye[0] + right[0] * FireWhipCurve.SHOULDER_RIGHT,
                eye[1] - FireWhipCurve.SHOULDER_DOWN,
                eye[2] + right[2] * FireWhipCurve.SHOULDER_RIGHT};
    }

    /** The shoulder on {@code side} (+1 the right, -1 the left) of {@link #shoulder}. */
    public static double[] shoulder(double[] eye, double[] look, int side) {
        double[] right = rightOf(look);
        return new double[] {
                eye[0] + right[0] * FireWhipCurve.SHOULDER_RIGHT * side,
                eye[1] - FireWhipCurve.SHOULDER_DOWN,
                eye[2] + right[2] * FireWhipCurve.SHOULDER_RIGHT * side};
    }

    /**
     * The side a barrage lash bows to as {@link #arc} takes it ({@code +1} the left of its heading, {@code -1}
     * the right): the OUTSIDE of the hand that throws it, so the right hand's lash (even throw index) bows to the
     * right of the body and the left hand's to the left.
     */
    public static double barrageSide(int throwIndex) {
        return throwIndex % 2 == 0 ? -1.0 : 1.0;
    }

    /** The horizontal unit vector to the caster's right for a look direction. */
    public static double[] rightOf(double[] look) {
        double h = Math.hypot(look[0], look[2]);
        if (!(h > 1e-6) || !Double.isFinite(h)) return new double[] {-1, 0, 0};
        return new double[] {-look[2] / h, 0, look[0] / h};
    }

    /**
     * {@code count} unit directions fanned symmetrically about {@code look}, {@code stepDegrees}
     * apart, from the caster's right to left (index 0 is the right-most; the middle one, for an odd count, is
     * exactly the look). Rotation is about the world Y axis, so the pitch of the look is kept.
     * An empty array for a non-positive count, a non-finite input or a zero look.
     */
    public static double[][] fan(double[] look, int count, double stepDegrees) {
        double len = look == null ? Double.NaN : Math.sqrt(look[0] * look[0] + look[1] * look[1] + look[2] * look[2]);
        if (count <= 0 || !(len > EPS) || !Double.isFinite(len) || !Double.isFinite(stepDegrees)) {
            return new double[0][];
        }
        double[][] out = new double[count][];
        for (int i = 0; i < count; i++) {
            double yaw = Math.toRadians((i - (count - 1) / 2.0) * stepDegrees);
            double c = Math.cos(yaw), s = Math.sin(yaw);
            double x = look[0] / len, y = look[1] / len, z = look[2] / len;
            out[i] = new double[] {x * c + z * s, y, -x * s + z * c};
        }
        return out;
    }

    /** {@code from + (to - from) * fraction}: the tip of a lash that has unfurled that far. */
    public static double[] lerp(double[] from, double[] to, double fraction) {
        return new double[] {
                from[0] + (to[0] - from[0]) * fraction,
                from[1] + (to[1] - from[1]) * fraction,
                from[2] + (to[2] - from[2]) * fraction};
    }

    /**
     * {@code n} points of a lash from {@code from} to {@code to} (both endpoints exact), bulging
     * sideways: a parabolic offset of {@code liftFraction * chordLength} at the midpoint, along the
     * horizontal perpendicular of the chord, to the left for {@code side > 0} and the right for
     * {@code side < 0} (facing along the chord). A vertical or zero-length chord bulges toward +X.
     *
     * @throws IllegalArgumentException for fewer than 2 points
     */
    public static double[][] arc(double[] from, double[] to, double side, double liftFraction, int n) {
        if (n < 2) throw new IllegalArgumentException("n < 2");
        double dx = to[0] - from[0], dy = to[1] - from[1], dz = to[2] - from[2];
        double chord = Math.sqrt(dx * dx + dy * dy + dz * dz);
        double h = Math.hypot(dx, dz);
        // Left of the chord's heading, horizontal: facing +Z the left is +X.
        double[] perp = h > 1e-6 ? new double[] {dz / h, 0, -dx / h} : new double[] {1, 0, 0};
        double lift = Math.signum(side) * liftFraction * chord;
        double[][] pts = new double[n][];
        for (int i = 0; i < n; i++) {
            if (i == 0) { pts[i] = from.clone(); continue; }
            if (i == n - 1) { pts[i] = to.clone(); continue; }
            double f = i / (double) (n - 1);
            double bulge = 4 * f * (1 - f) * lift;
            pts[i] = new double[] {
                    from[0] + dx * f + perp[0] * bulge,
                    from[1] + dy * f,
                    from[2] + dz * f + perp[2] * bulge};
        }
        return pts;
    }

    /** How far (as a fraction of the chord) the DRAWN lash swings out of the straight line. */
    public static final double SWING_FRACTION = 0.34;

    /** {@link #swingArc(double[][], double)} of a fully unfurled lash. */
    public static double[][] swingArc(double[][] arc) {
        return swingArc(arc, 1.0);
    }

    /**
     * The lash as drawn (never as hit-tested): the same endpoints and point count as {@code arc},
     * bowed into a big arc - up and out to the side the gameplay curve bulges - whose belly sits
     * about mid-lash, so the rope leaves the hand, arcs over and out and lands on the target
     * instead of hanging over the caster's head. While it unfurls ({@code fraction} below 1) the
     * bow is deeper: the whip is thrown up and over first and flattens out toward the target.
     * Endpoints are exact; a degenerate chord returns a copy.
     */
    public static double[][] swingArc(double[][] arc, double fraction) {
        return swingArc(arc, fraction, false);
    }

    /** Weight of the sideways part of a barrage lash's bow (the plain lash uses 0.8). */
    public static final double SWEEP_LATERAL = 1.0;
    /** Weight of the upward part of a barrage lash's bow (the plain lash uses 0.55). */
    public static final double SWEEP_RISE = 0.2;

    /**
     * As {@link #swingArc(double[][], double)}; {@code sweep} bows the lash mostly SIDEWAYS (to the side
     * its gameplay curve bulges, which the barrage sets to the throwing hand's outside) with little rise, so
     * a right-hand lash swirls round the right of the body and a left-hand one round the left before both
     * come in to the target (the show's two whips).
     */
    public static double[][] swingArc(double[][] arc, double fraction, boolean sweep) {
        int n = arc.length;
        double[][] out = new double[n][];
        for (int i = 0; i < n; i++) out[i] = arc[i].clone();
        if (n < 3) return out;
        double[] a = arc[0], b = arc[n - 1];
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double chord = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!(chord > 1e-6)) return out;
        double h = Math.hypot(dx, dz);
        double[] perp = h > 1e-6 ? new double[] {dz / h, 0, -dx / h} : new double[] {1, 0, 0};
        double[] mid = arc[n / 2];
        double lateral = (mid[0] - (a[0] + dx * 0.5)) * perp[0] + (mid[2] - (a[2] + dz * 0.5)) * perp[2];
        double side = lateral < 0 ? -1 : 1;
        double f1 = Math.max(0.0, Math.min(1.0, fraction));
        double bow = SWING_FRACTION * chord * (1.0 + 0.6 * (1.0 - f1));
        // Cap the rise: a long lash must not climb out of sight above the caster.
        double rise = Math.min(1.0, 3.2 / Math.max(1e-6, bow));
        for (int i = 1; i < n - 1; i++) {
            double f = i / (double) (n - 1);
            double belly = Math.sin(Math.PI * Math.pow(f, 0.9)); // peaks a little past mid, 0 at both ends
            double o = bow * belly;
            double lat = sweep ? SWEEP_LATERAL : 0.8, up = sweep ? SWEEP_RISE : 0.55;
            out[i][0] += (perp[0] * side * lat) * o;
            out[i][1] += up * o * rise;
            out[i][2] += (perp[2] * side * lat) * o;
        }
        return out;
    }

    /**
     * Whether the lash polyline {@code points} passes within {@code radius} of the box
     * {@code boxMin..boxMax}: any segment of it enters the box inflated by {@code radius} on every
     * side ({@link ProjectileMath#segmentBoxEntry}, a swept test, so no segment can skip a thin
     * target). False for fewer than 2 points or any non-finite input.
     */
    public static boolean arcTouchesBox(double[][] points, double[] boxMin, double[] boxMax, double radius) {
        if (points == null || points.length < 2 || !Double.isFinite(radius) || radius < 0) return false;
        for (int i = 0; i + 1 < points.length; i++) {
            double[] a = points[i], b = points[i + 1];
            double t = ProjectileMath.segmentBoxEntry(a[0], a[1], a[2], b[0], b[1], b[2],
                    boxMin[0] - radius, boxMin[1] - radius, boxMin[2] - radius,
                    boxMax[0] + radius, boxMax[1] + radius, boxMax[2] + radius);
            if (t >= 0) return true;
        }
        return false;
    }

    /**
     * Distance along the lash (blocks, from its first point) at which it first touches the box, or
     * {@code +infinity} if it never does; used to pick which creature a lash grabs (the nearest
     * one to the caster along the lash). Same inflation and sweep as {@link #arcTouchesBox}.
     */
    public static double distanceToFirstTouch(double[][] points, double[] boxMin, double[] boxMax, double radius) {
        if (points == null || points.length < 2 || !Double.isFinite(radius) || radius < 0) {
            return Double.POSITIVE_INFINITY;
        }
        double walked = 0.0;
        for (int i = 0; i + 1 < points.length; i++) {
            double[] a = points[i], b = points[i + 1];
            double seg = Math.sqrt((b[0] - a[0]) * (b[0] - a[0]) + (b[1] - a[1]) * (b[1] - a[1])
                    + (b[2] - a[2]) * (b[2] - a[2]));
            double t = ProjectileMath.segmentBoxEntry(a[0], a[1], a[2], b[0], b[1], b[2],
                    boxMin[0] - radius, boxMin[1] - radius, boxMin[2] - radius,
                    boxMax[0] + radius, boxMax[1] + radius, boxMax[2] + radius);
            if (t >= 0) return walked + t * seg;
            walked += seg;
        }
        return Double.POSITIVE_INFINITY;
    }
}
