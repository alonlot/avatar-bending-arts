package com.avatarbending.primitive.vfx;

/**
 * A round tube along a polyline, with a per-point radius: a stream's body, a water tendril, a
 * vortex filament. Ring frames are carried along by parallel transport (no twisting where the
 * curve bends), U runs along the arc length ({@code uPerBlock} repeats per block plus
 * {@code uOffset}), V wraps around. Alpha is the {@link Surface}'s view-dependent term times the
 * per-point {@code alphas}. Pure.
 */
public final class TubeMesh {

    private TubeMesh() {}

    /** @return quads emitted, {@code (n-1) * sides} */
    public static int build(MeshSink sink, View view, double[] points, double[] radii, float[] alphas, int n,
                            int sides, float uOffset, float uPerBlock, Surface s) {
        if (n < 2) return 0;
        sides = Math.max(3, sides);
        // Ring frames by parallel transport of an initial normal.
        double[] nx = new double[n], ny = new double[n], nz = new double[n];
        double[] bx = new double[n], by = new double[n], bz = new double[n];
        double[] arc = new double[n];
        double[] t = tangent(points, n, 0);
        Basis first = Basis.around(t[0], t[1], t[2]);
        double cnx = first.ux, cny = first.uy, cnz = first.uz;
        for (int i = 0; i < n; i++) {
            t = tangent(points, n, i);
            // Remove the tangent component from the carried normal, renormalise.
            double d = cnx * t[0] + cny * t[1] + cnz * t[2];
            cnx -= d * t[0]; cny -= d * t[1]; cnz -= d * t[2];
            double l = Math.sqrt(cnx * cnx + cny * cny + cnz * cnz);
            if (l < 1e-9) {
                Basis f = Basis.around(t[0], t[1], t[2]);
                cnx = f.ux; cny = f.uy; cnz = f.uz;
            } else {
                cnx /= l; cny /= l; cnz /= l;
            }
            nx[i] = cnx; ny[i] = cny; nz[i] = cnz;
            bx[i] = t[1] * cnz - t[2] * cny;
            by[i] = t[2] * cnx - t[0] * cnz;
            bz[i] = t[0] * cny - t[1] * cnx;
            if (i > 0) {
                double dx = points[i * 3] - points[i * 3 - 3], dy = points[i * 3 + 1] - points[i * 3 - 2],
                        dz = points[i * 3 + 2] - points[i * 3 - 1];
                arc[i] = arc[i - 1] + Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
        }
        int quads = 0;
        for (int i = 1; i < n; i++) {
            for (int k = 0; k < sides; k++) {
                emit(sink, view, points, radii, alphas, nx, ny, nz, bx, by, bz, arc, i - 1, k, sides, uOffset, uPerBlock, s);
                emit(sink, view, points, radii, alphas, nx, ny, nz, bx, by, bz, arc, i, k, sides, uOffset, uPerBlock, s);
                emit(sink, view, points, radii, alphas, nx, ny, nz, bx, by, bz, arc, i, k + 1, sides, uOffset, uPerBlock, s);
                emit(sink, view, points, radii, alphas, nx, ny, nz, bx, by, bz, arc, i - 1, k + 1, sides, uOffset, uPerBlock, s);
                quads++;
            }
        }
        return quads;
    }

    private static void emit(MeshSink sink, View view, double[] pts, double[] radii, float[] alphas,
                             double[] nx, double[] ny, double[] nz, double[] bx, double[] by, double[] bz,
                             double[] arc, int i, int k, int sides, float uOffset, float uPerBlock, Surface s) {
        double ang = 2 * Math.PI * k / sides;
        double c = Math.cos(ang), sn = Math.sin(ang);
        double ox = nx[i] * c + bx[i] * sn, oy = ny[i] * c + by[i] * sn, oz = nz[i] * c + bz[i] * sn;
        double r = radii[i];
        double px = pts[i * 3] + ox * r, py = pts[i * 3 + 1] + oy * r, pz = pts[i * 3 + 2] + oz * r;
        float alpha = s.alphaFor(view.facing(px, py, pz, ox, oy, oz)) * (alphas == null ? 1f : alphas[i]);
        float u = uOffset + (float) (arc[i] * uPerBlock);
        float v = s.vOffset + s.vRepeat * k / (float) sides;
        sink.vertex(px, py, pz, u, v, s.r, s.g, s.b, alpha);
    }

    private static double[] tangent(double[] p, int n, int i) {
        int i0 = Math.max(0, i - 1), i1 = Math.min(n - 1, i + 1);
        double tx = p[i1 * 3] - p[i0 * 3], ty = p[i1 * 3 + 1] - p[i0 * 3 + 1], tz = p[i1 * 3 + 2] - p[i0 * 3 + 2];
        double l = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (l < 1e-12) return new double[] {0, 0, 1};
        return new double[] {tx / l, ty / l, tz / l};
    }
}
