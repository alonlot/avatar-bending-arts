package com.avatarbending.core.combat.clash;

/**
 * The contact test of two moving bodies: each body is a ball of some radius that moved along a segment during
 * the last tick; they touch when the closest points of the two segments are within the sum of the radii. Testing
 * the swept segment (not just the end point) stops two fast shots flying through each other in one tick. Pure.
 */
public final class ClashGeometry {
    private ClashGeometry() {}

    /** Squared distance between the closest points of segments p1-q1 and p2-q2 (each as x, y, z). */
    public static double segmentDistanceSq(double[] p1, double[] q1, double[] p2, double[] q2) {
        double[] d1 = sub(q1, p1), d2 = sub(q2, p2), r = sub(p1, p2);
        double a = dot(d1, d1), e = dot(d2, d2), f = dot(d2, r);
        double s, t;
        final double eps = 1e-12;
        if (a <= eps && e <= eps) {
            s = 0; t = 0;
        } else if (a <= eps) {
            s = 0; t = clamp01(f / e);
        } else {
            double c = dot(d1, r);
            if (e <= eps) {
                t = 0; s = clamp01(-c / a);
            } else {
                double b = dot(d1, d2), denom = a * e - b * b;
                s = denom > eps ? clamp01((b * f - c * e) / denom) : 0.0;
                t = (b * s + f) / e;
                if (t < 0.0) { t = 0.0; s = clamp01(-c / a); }
                else if (t > 1.0) { t = 1.0; s = clamp01((b - c) / a); }
            }
        }
        double dx = (p1[0] + d1[0] * s) - (p2[0] + d2[0] * t);
        double dy = (p1[1] + d1[1] * s) - (p2[1] + d2[1] * t);
        double dz = (p1[2] + d1[2] * s) - (p2[2] + d2[2] * t);
        return dx * dx + dy * dy + dz * dz;
    }

    /** True if two balls that swept the given segments in one tick touch. */
    public static boolean touch(double[] p1, double[] q1, double r1, double[] p2, double[] q2, double r2) {
        double reach = r1 + r2;
        return segmentDistanceSq(p1, q1, p2, q2) <= reach * reach;
    }

    /** The mid point between the closest points is close enough to the mid of the two end points for an effect. */
    public static double[] meetingPoint(double[] q1, double[] q2) {
        return new double[]{(q1[0] + q2[0]) / 2, (q1[1] + q2[1]) / 2, (q1[2] + q2[2]) / 2};
    }

    private static double[] sub(double[] a, double[] b) { return new double[]{a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }

    private static double clamp01(double v) { return v < 0 ? 0 : Math.min(v, 1); }
}
