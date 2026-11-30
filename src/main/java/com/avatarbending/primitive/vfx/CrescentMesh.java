package com.avatarbending.primitive.vfx;

/**
 * A flat crescent in the plane perpendicular to {@code basis.w}: the shape of a blade arc, a
 * spinning disc's cutting edge, a slash trail. The arc is centred on the basis' {@code u} axis and
 * spans {@code arcRadians}; its outer edge sits at {@code radius} and its thickness swells from
 * zero at both tips to {@code width} at the middle ({@code sin(pi s)^0.7}), so it reads as a moon,
 * not a band. {@code lead} in [0, 1] shifts the fattest point toward the leading tip (a slash is
 * thickest just behind its edge). U runs along the arc 0..1, V across it, 0 inner and 1 outer.
 * Rendered two sided. Pure.
 */
public final class CrescentMesh {

    private CrescentMesh() {}

    /** Thickness fraction (0..1 of the full width) at arc fraction {@code s}. */
    public static double thicknessAt(double s, double lead) {
        s = Math.max(0.0, Math.min(1.0, s));
        double l = Math.max(0.0, Math.min(0.9, lead));
        // Remap so the peak moves from 0.5 toward 1 as lead grows.
        double peak = 0.5 + 0.5 * l;
        double x = s <= peak ? 0.5 * s / peak : 0.5 + 0.5 * (s - peak) / (1.0 - peak);
        return Math.pow(Math.sin(Math.PI * x), 0.7);
    }

    /** @return quads emitted, {@code segments} */
    public static int build(MeshSink sink, double cx, double cy, double cz, Basis basis, double radius,
                            double width, double arcRadians, double lead, int segments,
                            float r, float g, float b, float a) {
        segments = Math.max(2, segments);
        double[] p = new double[3];
        int quads = 0;
        for (int i = 0; i < segments; i++) {
            double s0 = i / (double) segments, s1 = (i + 1) / (double) segments;
            double a0 = (s0 - 0.5) * arcRadians, a1 = (s1 - 0.5) * arcRadians;
            double in0 = radius - width * thicknessAt(s0, lead), in1 = radius - width * thicknessAt(s1, lead);
            float al0 = a * (float) Math.pow(Math.max(0, Math.sin(Math.PI * s0)), 0.25);
            float al1 = a * (float) Math.pow(Math.max(0, Math.sin(Math.PI * s1)), 0.25);
            emit(sink, cx, cy, cz, basis, in0, a0, (float) s0, 0f, r, g, b, al0, p);
            emit(sink, cx, cy, cz, basis, in1, a1, (float) s1, 0f, r, g, b, al1, p);
            emit(sink, cx, cy, cz, basis, radius, a1, (float) s1, 1f, r, g, b, al1, p);
            emit(sink, cx, cy, cz, basis, radius, a0, (float) s0, 1f, r, g, b, al0, p);
            quads++;
        }
        return quads;
    }

    private static void emit(MeshSink sink, double cx, double cy, double cz, Basis basis, double rad, double ang,
                             float u, float v, float r, float g, float b, float a, double[] p) {
        basis.point(cx, cy, cz, Math.cos(ang) * rad, Math.sin(ang) * rad, 0, p);
        sink.vertex(p[0], p[1], p[2], u, v, r, g, b, a);
    }
}
