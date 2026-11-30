package com.avatarbending.primitive.vfx;

/**
 * An open cone (or flared tube) from an apex along an axis: breath and jet volumes, a stream's
 * body, a tornado funnel. Radius goes from {@code r0} at the apex to {@code r1} at {@code length},
 * shaped by {@code profile} ({@code r = r0 + (r1-r0) * t^profile}; below 1 flares early, above 1
 * flares late). Alpha fades in over the first {@code fadeIn} fraction of the length and out over
 * the last {@code fadeOut}, times the view-dependent {@link Surface} term. {@code wobble} ruffles
 * the radius (a fraction of it) with a travelling ripple at phase {@code time}, so a held flame
 * churns. U wraps around, V runs along the length; both scroll with the surface offsets. Pure.
 */
public final class ConeMesh {

    private ConeMesh() {}

    /** @return quads emitted, {@code rings * segments} */
    public static int build(MeshSink sink, View view, double ax, double ay, double az, Basis basis,
                            double length, double r0, double r1, double profile, int rings, int segments,
                            double fadeIn, double fadeOut, double wobble, double time, Surface s) {
        rings = Math.max(1, rings);
        segments = Math.max(3, segments);
        double[] p = new double[3];
        double[] n = new double[3];
        int quads = 0;
        for (int i = 0; i < rings; i++) {
            for (int j = 0; j < segments; j++) {
                v(sink, view, ax, ay, az, basis, length, r0, r1, profile, i, j, rings, segments, fadeIn, fadeOut, wobble, time, s, p, n);
                v(sink, view, ax, ay, az, basis, length, r0, r1, profile, i, j + 1, rings, segments, fadeIn, fadeOut, wobble, time, s, p, n);
                v(sink, view, ax, ay, az, basis, length, r0, r1, profile, i + 1, j + 1, rings, segments, fadeIn, fadeOut, wobble, time, s, p, n);
                v(sink, view, ax, ay, az, basis, length, r0, r1, profile, i + 1, j, rings, segments, fadeIn, fadeOut, wobble, time, s, p, n);
                quads++;
            }
        }
        return quads;
    }

    /** Radius at fraction {@code t} of the length, before wobble. */
    public static double radiusAt(double t, double r0, double r1, double profile) {
        t = Math.max(0.0, Math.min(1.0, t));
        return r0 + (r1 - r0) * Math.pow(t, Math.max(0.05, profile));
    }

    /** Alpha multiplier at fraction {@code t} of the length from the fades alone. */
    public static double fadeAt(double t, double fadeIn, double fadeOut) {
        double in = fadeIn <= 0 ? 1.0 : Math.min(1.0, t / fadeIn);
        double out = fadeOut <= 0 ? 1.0 : Math.min(1.0, (1.0 - t) / fadeOut);
        return Math.max(0.0, Math.min(in, out));
    }

    private static void v(MeshSink sink, View view, double ax, double ay, double az, Basis basis, double length,
                          double r0, double r1, double profile, int ring, int seg, int rings, int segments,
                          double fadeIn, double fadeOut, double wobble, double time, Surface s,
                          double[] p, double[] n) {
        double t = ring / (double) rings;
        double phi = 2 * Math.PI * seg / segments;
        double radius = radiusAt(t, r0, r1, profile);
        if (wobble > 0) {
            radius *= 1.0 + wobble * (0.6 * Math.sin(phi * 3 + t * 9.0 - time * 7.0)
                    + 0.4 * Math.sin(phi * 5 - t * 13.0 + time * 5.0));
        }
        double c = Math.cos(phi), sn = Math.sin(phi);
        basis.point(ax, ay, az, c * radius, sn * radius, t * length, p);
        // Outward normal of a cone surface, slope ignored (it only steers the soft edge).
        basis.point(0, 0, 0, c, sn, 0, n);
        double facing = view.facing(p[0], p[1], p[2], n[0], n[1], n[2]);
        float alpha = s.alphaFor(facing) * (float) fadeAt(t, fadeIn, fadeOut);
        float u = s.uOffset + s.uRepeat * seg / (float) segments;
        float v = s.vOffset + s.vRepeat * (float) t;
        sink.vertex(p[0], p[1], p[2], u, v, s.r, s.g, s.b, alpha);
    }
}
