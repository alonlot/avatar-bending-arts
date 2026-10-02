package com.avatarbending.ability.fire;

import java.util.Random;

/**
 * The jagged shape of a lightning stroke as pure maths (no Minecraft types): the control points of
 * the ribbon {@link LightningVfx} draws. A bolt is a zig-zag, not a curve: each control point is
 * pushed sideways by a random amount (a Catmull-Rom ribbon through them then reads as forked,
 * crackling lightning). The shape is DETERMINISTIC in its seed - the server decides it once and
 * every viewer receives the same points - and the last point is always exactly the strike point.
 */
public final class LightningBoltPath {

    private LightningBoltPath() {}

    /**
     * A stroke from {@code from} to {@code to}: {@code segments + 1} points, the first exactly
     * {@code from} and the last exactly {@code to}. In between each point sits on the straight
     * chord and is displaced perpendicular to it by up to {@code jitter} blocks, scaled by
     * {@code sin(pi * t)} so the stroke is pinned at both ends.
     *
     * @param segments at least 1
     * @param jitter   maximum sideways displacement in blocks, finite and non-negative
     */
    public static double[][] stroke(double[] from, double[] to, int segments, double jitter, long seed) {
        if (segments < 1) throw new IllegalArgumentException("segments " + segments);
        if (!(jitter >= 0.0) || !Double.isFinite(jitter)) throw new IllegalArgumentException("jitter " + jitter);
        double[] chord = {to[0] - from[0], to[1] - from[1], to[2] - from[2]};
        double[] u = perpendicular(chord);
        double[] v = cross(unit(chord), u);
        Random rng = new Random(seed);
        double[][] points = new double[segments + 1][];
        for (int i = 0; i <= segments; i++) {
            double t = i / (double) segments;
            if (i == 0) { points[i] = from.clone(); continue; }
            if (i == segments) { points[i] = to.clone(); continue; }
            double envelope = Math.sin(Math.PI * t) * jitter;
            double a = (rng.nextDouble() * 2.0 - 1.0) * envelope;
            double b = (rng.nextDouble() * 2.0 - 1.0) * envelope;
            points[i] = new double[] {
                    from[0] + chord[0] * t + u[0] * a + v[0] * b,
                    from[1] + chord[1] * t + u[1] * a + v[1] * b,
                    from[2] + chord[2] * t + u[2] * a + v[2] * b};
        }
        return points;
    }

    /** A stable seed from a position (a strike's point), so the same strike always draws the same bolt. */
    public static long seedFor(double x, double y, double z) {
        long h = Double.doubleToLongBits(x) * 31L + Double.doubleToLongBits(y);
        h = h * 31L + Double.doubleToLongBits(z);
        return h ^ (h >>> 29);
    }

    /** {@code v} normalised; a zero vector becomes world-up (a degenerate chord still has a frame). */
    private static double[] unit(double[] v) {
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (!(len > 1e-12)) return new double[] {0, 1, 0};
        return new double[] {v[0] / len, v[1] / len, v[2] / len};
    }

    /** A unit vector perpendicular to {@code v}, as close to world-up as possible (any if v is vertical). */
    private static double[] perpendicular(double[] v) {
        double[] d = unit(v);
        double[] up = {0, 1, 0};
        double dot = up[0] * d[0] + up[1] * d[1] + up[2] * d[2];
        double[] p = {up[0] - d[0] * dot, up[1] - d[1] * dot, up[2] - d[2] * dot};
        double len = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
        if (len < 1e-6) {
            // Vertical chord: any horizontal direction will do.
            p = cross(d, new double[] {1, 0, 0});
            len = Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]);
        }
        return new double[] {p[0] / len, p[1] / len, p[2] / len};
    }

    private static double[] cross(double[] a, double[] b) {
        return new double[] {
                a[1] * b[2] - a[2] * b[1],
                a[2] * b[0] - a[0] * b[2],
                a[0] * b[1] - a[1] * b[0]};
    }
}
