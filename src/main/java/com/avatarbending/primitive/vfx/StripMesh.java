package com.avatarbending.primitive.vfx;

/**
 * A camera-facing ribbon along a polyline: the textured replacement for the old untextured
 * gradient strip. U runs ALONG the ribbon in texture repeats ({@code uPerBlock} per block of arc
 * length, plus {@code uOffset}, which the caller advances over time to scroll a tileable noise
 * texture down the ribbon); V runs ACROSS it, 0 on one edge and 1 on the other, so a texture with
 * soft top and bottom rows gives soft edges. Width and alpha are per point (taper, fade).
 * Pure, no Minecraft types.
 */
public final class StripMesh {

    private StripMesh() {}

    /**
     * @param points     {@code n*3} positions, {@code n >= 2}
     * @param halfWidths {@code n} half-widths
     * @param alphas     {@code n} alpha multipliers (null = all 1)
     * @return quads emitted ({@code n-1} unless segments are degenerate)
     */
    public static int build(MeshSink sink, View view, double[] points, double[] halfWidths, float[] alphas,
                            int n, float uOffset, float uPerBlock, float r, float g, float b, float a) {
        if (n < 2) return 0;
        double[] side = new double[3 * n];
        double[] arc = new double[n];
        for (int i = 0; i < n; i++) {
            int i0 = Math.max(0, i - 1), i1 = Math.min(n - 1, i + 1);
            double tx = points[i1 * 3] - points[i0 * 3];
            double ty = points[i1 * 3 + 1] - points[i0 * 3 + 1];
            double tz = points[i1 * 3 + 2] - points[i0 * 3 + 2];
            double cx = view.x - points[i * 3], cy = view.y - points[i * 3 + 1], cz = view.z - points[i * 3 + 2];
            double sx = ty * cz - tz * cy, sy = tz * cx - tx * cz, sz = tx * cy - ty * cx;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1e-9) {
                if (i > 0) {
                    side[i * 3] = side[i * 3 - 3]; side[i * 3 + 1] = side[i * 3 - 2]; side[i * 3 + 2] = side[i * 3 - 1];
                } else {
                    Basis f = Basis.around(tx, ty, tz);
                    side[0] = f.ux; side[1] = f.uy; side[2] = f.uz;
                }
            } else {
                side[i * 3] = sx / sl; side[i * 3 + 1] = sy / sl; side[i * 3 + 2] = sz / sl;
            }
            if (i > 0) {
                double dx = points[i * 3] - points[i * 3 - 3];
                double dy = points[i * 3 + 1] - points[i * 3 - 2];
                double dz = points[i * 3 + 2] - points[i * 3 - 1];
                arc[i] = arc[i - 1] + Math.sqrt(dx * dx + dy * dy + dz * dz);
            }
        }
        int quads = 0;
        for (int i = 1; i < n; i++) {
            int p = i - 1;
            if (arc[i] - arc[p] < 1e-9) continue;
            float up = uOffset + (float) (arc[p] * uPerBlock);
            float ui = uOffset + (float) (arc[i] * uPerBlock);
            float ap = a * (alphas == null ? 1f : alphas[p]);
            float ai = a * (alphas == null ? 1f : alphas[i]);
            double wp = halfWidths[p], wi = halfWidths[i];
            sink.vertex(points[p * 3] - side[p * 3] * wp, points[p * 3 + 1] - side[p * 3 + 1] * wp,
                    points[p * 3 + 2] - side[p * 3 + 2] * wp, up, 0f, r, g, b, ap);
            sink.vertex(points[i * 3] - side[i * 3] * wi, points[i * 3 + 1] - side[i * 3 + 1] * wi,
                    points[i * 3 + 2] - side[i * 3 + 2] * wi, ui, 0f, r, g, b, ai);
            sink.vertex(points[i * 3] + side[i * 3] * wi, points[i * 3 + 1] + side[i * 3 + 1] * wi,
                    points[i * 3 + 2] + side[i * 3 + 2] * wi, ui, 1f, r, g, b, ai);
            sink.vertex(points[p * 3] + side[p * 3] * wp, points[p * 3 + 1] + side[p * 3 + 1] * wp,
                    points[p * 3 + 2] + side[p * 3 + 2] * wp, up, 1f, r, g, b, ap);
            quads++;
        }
        return quads;
    }

    /** Total arc length of the first {@code n} points. */
    public static double length(double[] points, int n) {
        double total = 0;
        for (int i = 1; i < n; i++) {
            double dx = points[i * 3] - points[i * 3 - 3];
            double dy = points[i * 3 + 1] - points[i * 3 - 2];
            double dz = points[i * 3 + 2] - points[i * 3 - 1];
            total += Math.sqrt(dx * dx + dy * dy + dz * dz);
        }
        return total;
    }
}
