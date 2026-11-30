package com.avatarbending.primitive.vfx;

import java.util.ArrayList;
import java.util.List;

/** Test sink: keeps every vertex. */
final class RecordingSink implements MeshSink {

    record V(double x, double y, double z, float u, float v, float r, float g, float b, float a) {}

    final List<V> vertices = new ArrayList<>();

    @Override
    public void vertex(double x, double y, double z, float u, float v, float r, float g, float b, float a) {
        vertices.add(new V(x, y, z, u, v, r, g, b, a));
    }

    int quads() { return vertices.size() / 4; }

    boolean allFinite() {
        for (V v : vertices) {
            if (!Double.isFinite(v.x) || !Double.isFinite(v.y) || !Double.isFinite(v.z)
                    || !Float.isFinite(v.u) || !Float.isFinite(v.v) || !Float.isFinite(v.a)) return false;
        }
        return true;
    }

    float minAlpha() {
        float m = Float.MAX_VALUE;
        for (V v : vertices) m = Math.min(m, v.a);
        return m;
    }

    float maxAlpha() {
        float m = -Float.MAX_VALUE;
        for (V v : vertices) m = Math.max(m, v.a);
        return m;
    }
}
