package com.avatarbending.primitive.vfx;

/**
 * A sphere, or a cap of one, around an axis: fireball shells, shield domes, vortex shells, water
 * bodies. The polar angle runs from the pole on {@code +axis} ({@code theta = 0}) to
 * {@code capRadians} ({@code PI} = whole sphere, {@code PI/2} = hemisphere dome). U wraps around the
 * axis ({@code uRepeat} times), V runs pole to cap edge ({@code vRepeat} times); both scroll with
 * the surface offsets. Alpha is view dependent through {@link Surface#alphaFor}; a partial cap also
 * fades over its last {@code edgeFade} fraction so a dome has no hard rim. Pure.
 */
public final class ShellMesh {

    private ShellMesh() {}

    /**
     * @param rings    latitude bands, at least 1
     * @param segments longitude segments, at least 3
     * @param squashW  scale along the axis (1 = round; below 1 flattens into a lens/disc)
     * @return quads emitted, always {@code rings * segments}
     */
    public static int build(MeshSink sink, View view, double cx, double cy, double cz, Basis basis,
                            double radius, double capRadians, double squashW, int rings, int segments,
                            double edgeFade, Surface s) {
        rings = Math.max(1, rings);
        segments = Math.max(3, segments);
        double cap = Math.max(1e-3, Math.min(Math.PI, capRadians));
        boolean partial = cap < Math.PI - 1e-6;
        double[] p = new double[3];
        double[] q = new double[3];
        int quads = 0;
        for (int i = 0; i < rings; i++) {
            double t0 = cap * i / rings, t1 = cap * (i + 1) / rings;
            for (int j = 0; j < segments; j++) {
                double f0 = 2 * Math.PI * j / segments, f1 = 2 * Math.PI * (j + 1) / segments;
                vertex(sink, view, cx, cy, cz, basis, radius, squashW, t0, f0, cap, partial, edgeFade, s, i, j, rings, segments, p, q);
                vertex(sink, view, cx, cy, cz, basis, radius, squashW, t0, f1, cap, partial, edgeFade, s, i, j + 1, rings, segments, p, q);
                vertex(sink, view, cx, cy, cz, basis, radius, squashW, t1, f1, cap, partial, edgeFade, s, i + 1, j + 1, rings, segments, p, q);
                vertex(sink, view, cx, cy, cz, basis, radius, squashW, t1, f0, cap, partial, edgeFade, s, i + 1, j, rings, segments, p, q);
                quads++;
            }
        }
        return quads;
    }

    private static void vertex(MeshSink sink, View view, double cx, double cy, double cz, Basis basis,
                               double radius, double squashW, double theta, double phi, double cap,
                               boolean partial, double edgeFade, Surface s, int ring, int seg,
                               int rings, int segments, double[] p, double[] n) {
        double st = Math.sin(theta), ct = Math.cos(theta);
        double a = st * Math.cos(phi), b = st * Math.sin(phi), c = ct;
        basis.point(cx, cy, cz, a * radius, b * radius, c * radius * squashW, p);
        basis.point(0, 0, 0, a, b, c, n);
        double facing = view.facing(p[0], p[1], p[2], n[0], n[1], n[2]);
        float alpha = s.alphaFor(facing);
        if (partial && edgeFade > 0) {
            double fromEdge = (cap - theta) / (cap * edgeFade);
            alpha *= (float) Math.max(0.0, Math.min(1.0, fromEdge));
        }
        float u = s.uOffset + s.uRepeat * seg / (float) segments;
        float v = s.vOffset + s.vRepeat * ring / (float) rings;
        sink.vertex(p[0], p[1], p[2], u, v, s.r, s.g, s.b, alpha);
    }
}
