package com.avatarbending.primitive.vfx;

/**
 * A flat ring between two radii in the plane normal to {@code basis.w}: an expanding shockwave, a
 * ground ring, a ripple. U wraps around ({@code uRepeat} times plus {@code uOffset}), V runs inner
 * (0) to outer (1). Alpha goes from {@code alphaInner} to {@code alphaOuter} across the band.
 * Rendered two sided. Pure.
 */
public final class AnnulusMesh {

    private AnnulusMesh() {}

    /** @return quads emitted, {@code segments} */
    public static int build(MeshSink sink, double cx, double cy, double cz, Basis basis, double inner, double outer,
                            int segments, float uRepeat, float uOffset, float alphaInner, float alphaOuter,
                            float r, float g, float b, float a) {
        segments = Math.max(3, segments);
        double[] p = new double[3];
        for (int i = 0; i < segments; i++) {
            double a0 = 2 * Math.PI * i / segments, a1 = 2 * Math.PI * (i + 1) / segments;
            float u0 = uOffset + uRepeat * i / (float) segments, u1 = uOffset + uRepeat * (i + 1) / (float) segments;
            emit(sink, cx, cy, cz, basis, inner, a0, u0, 0f, r, g, b, a * alphaInner, p);
            emit(sink, cx, cy, cz, basis, inner, a1, u1, 0f, r, g, b, a * alphaInner, p);
            emit(sink, cx, cy, cz, basis, outer, a1, u1, 1f, r, g, b, a * alphaOuter, p);
            emit(sink, cx, cy, cz, basis, outer, a0, u0, 1f, r, g, b, a * alphaOuter, p);
        }
        return segments;
    }

    private static void emit(MeshSink sink, double cx, double cy, double cz, Basis basis, double rad, double ang,
                             float u, float v, float r, float g, float b, float a, double[] p) {
        basis.point(cx, cy, cz, Math.cos(ang) * rad, Math.sin(ang) * rad, 0, p);
        sink.vertex(p[0], p[1], p[2], u, v, r, g, b, a);
    }
}
