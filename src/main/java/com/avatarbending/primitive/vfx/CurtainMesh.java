package com.avatarbending.primitive.vfx;

/**
 * A vertical band standing on a base polyline: a wall of flame, a ring of fire, a water wall, a
 * dust curtain. Each base point rises {@code heights[i]} along {@code (upX, upY, upZ)} (unit).
 * {@code closed} joins the last point back to the first (a ring). U runs along the base in
 * {@code uPerBlock} repeats per block (plus {@code uOffset}), V runs from the top
 * ({@code vOffset}) to the bottom ({@code vOffset + 1}), so a flame texture with its tongue tips at
 * the top of the image stands upright, and scrolling {@code vOffset} makes the flames rise. Alpha goes from
 * {@code alphaBottom} to {@code alphaTop} up the band and, when open, fades over {@code endFade}
 * blocks at each end. Pure.
 */
public final class CurtainMesh {

    private CurtainMesh() {}

    /** @return quads emitted: {@code n-1}, or {@code n} when closed */
    public static int build(MeshSink sink, double[] base, double[] heights, int n, boolean closed,
                            double upX, double upY, double upZ, float uOffset, float uPerBlock, float vOffset,
                            float alphaBottom, float alphaTop, double endFade,
                            float r, float g, float b, float a) {
        if (n < 2) return 0;
        int segs = closed ? n : n - 1;
        double total = 0;
        double[] arc = new double[n + 1];
        for (int i = 1; i <= n; i++) {
            int cur = i % n, prev = i - 1;
            if (i == n && !closed) break;
            double dx = base[cur * 3] - base[prev * 3];
            double dy = base[cur * 3 + 1] - base[prev * 3 + 1];
            double dz = base[cur * 3 + 2] - base[prev * 3 + 2];
            total += Math.sqrt(dx * dx + dy * dy + dz * dz);
            arc[i] = total;
        }
        double openLength = closed ? total : arc[n - 1];
        int quads = 0;
        for (int k = 0; k < segs; k++) {
            int i0 = k, i1 = (k + 1) % n;
            double s0 = arc[k], s1 = arc[k + 1];
            float u0 = uOffset + (float) (s0 * uPerBlock), u1 = uOffset + (float) (s1 * uPerBlock);
            float e0 = closed ? 1f : endFactor(s0, openLength, endFade);
            float e1 = closed ? 1f : endFactor(s1, openLength, endFade);
            double h0 = heights[i0], h1 = heights[i1];
            sink.vertex(base[i0 * 3], base[i0 * 3 + 1], base[i0 * 3 + 2], u0, vOffset + 1f, r, g, b, a * alphaBottom * e0);
            sink.vertex(base[i1 * 3], base[i1 * 3 + 1], base[i1 * 3 + 2], u1, vOffset + 1f, r, g, b, a * alphaBottom * e1);
            sink.vertex(base[i1 * 3] + upX * h1, base[i1 * 3 + 1] + upY * h1, base[i1 * 3 + 2] + upZ * h1,
                    u1, vOffset, r, g, b, a * alphaTop * e1);
            sink.vertex(base[i0 * 3] + upX * h0, base[i0 * 3 + 1] + upY * h0, base[i0 * 3 + 2] + upZ * h0,
                    u0, vOffset, r, g, b, a * alphaTop * e0);
            quads++;
        }
        return quads;
    }

    /** End fade of an open band: 0 at either end, 1 once {@code endFade} blocks in. */
    public static float endFactor(double s, double length, double endFade) {
        if (endFade <= 0) return 1f;
        double d = Math.min(s, length - s);
        return (float) Math.max(0.0, Math.min(1.0, d / endFade));
    }

    /** {@code count} points evenly round a circle of {@code radius} in the plane normal to {@code basis.w}. */
    public static double[] circle(double cx, double cy, double cz, Basis basis, double radius, int count, double phase) {
        double[] out = new double[count * 3];
        double[] p = new double[3];
        for (int i = 0; i < count; i++) {
            double ang = phase + 2 * Math.PI * i / count;
            basis.point(cx, cy, cz, Math.cos(ang) * radius, Math.sin(ang) * radius, 0, p);
            out[i * 3] = p[0]; out[i * 3 + 1] = p[1]; out[i * 3 + 2] = p[2];
        }
        return out;
    }
}
