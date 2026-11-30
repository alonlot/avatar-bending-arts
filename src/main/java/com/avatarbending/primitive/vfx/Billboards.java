package com.avatarbending.primitive.vfx;

/**
 * Camera-facing quads. {@link #quad} is a plain sprite turned to the viewer (optionally rolled);
 * {@link #axial} is a quad stretched along a segment and turned about it to face the viewer, the
 * shape of a spark streak, a beam or a velocity-stretched ember. Pure, no Minecraft types.
 */
public final class Billboards {

    private Billboards() {}

    /**
     * A square sprite of half-size {@code half} at {@code (cx, cy, cz)}, rolled by {@code roll}
     * radians in the screen plane, with the texture rectangle {@code u0,v0 - u1,v1}.
     */
    public static void quad(MeshSink sink, View view, double cx, double cy, double cz, double half, double roll,
                            float u0, float v0, float u1, float v1, float r, float g, float b, float a) {
        quad(sink, view, cx, cy, cz, half, half, roll, u0, v0, u1, v1, r, g, b, a);
    }

    /** {@link #quad} with separate half-width and half-height (screen-space). */
    public static void quad(MeshSink sink, View view, double cx, double cy, double cz, double halfW, double halfH,
                            double roll, float u0, float v0, float u1, float v1,
                            float r, float g, float b, float a) {
        double c = Math.cos(roll), s = Math.sin(roll);
        // Rolled right and up axes.
        double rx = view.rightX * c + view.upX * s, ry = view.rightY * c + view.upY * s, rz = view.rightZ * c + view.upZ * s;
        double ux = view.upX * c - view.rightX * s, uy = view.upY * c - view.rightY * s, uz = view.upZ * c - view.rightZ * s;
        rx *= halfW; ry *= halfW; rz *= halfW;
        ux *= halfH; uy *= halfH; uz *= halfH;
        sink.vertex(cx - rx - ux, cy - ry - uy, cz - rz - uz, u0, v1, r, g, b, a);
        sink.vertex(cx + rx - ux, cy + ry - uy, cz + rz - uz, u1, v1, r, g, b, a);
        sink.vertex(cx + rx + ux, cy + ry + uy, cz + rz + uz, u1, v0, r, g, b, a);
        sink.vertex(cx - rx + ux, cy - ry + uy, cz - rz + uz, u0, v0, r, g, b, a);
    }

    /**
     * A quad from {@code (ax, ay, az)} to {@code (bx, by, bz)}, {@code halfWidth} wide on each
     * side, turned about the segment to face the viewer. U runs along the segment (0 at a, 1 at b),
     * V across it. {@code alphaA}/{@code alphaB} multiply {@code a} at each end (a streak that
     * fades toward its tail).
     *
     * @return false when the segment is degenerate (nothing emitted)
     */
    public static boolean axial(MeshSink sink, View view, double ax, double ay, double az,
                                double bx, double by, double bz, double halfWidth,
                                float r, float g, float b, float a, float alphaA, float alphaB) {
        double tx = bx - ax, ty = by - ay, tz = bz - az;
        double len = Math.sqrt(tx * tx + ty * ty + tz * tz);
        if (len < 1e-9) return false;
        tx /= len; ty /= len; tz /= len;
        double mx = (ax + bx) * 0.5, my = (ay + by) * 0.5, mz = (az + bz) * 0.5;
        double cx = view.x - mx, cy = view.y - my, cz = view.z - mz;
        // side = tangent x toCamera
        double sx = ty * cz - tz * cy, sy = tz * cx - tx * cz, sz = tx * cy - ty * cx;
        double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1e-9) {
            // Looking straight down the segment: any perpendicular will do.
            Basis f = Basis.around(tx, ty, tz);
            sx = f.ux; sy = f.uy; sz = f.uz;
        } else {
            sx /= sl; sy /= sl; sz /= sl;
        }
        sx *= halfWidth; sy *= halfWidth; sz *= halfWidth;
        float aa = a * alphaA, ab = a * alphaB;
        sink.vertex(ax - sx, ay - sy, az - sz, 0f, 0f, r, g, b, aa);
        sink.vertex(bx - sx, by - sy, bz - sz, 1f, 0f, r, g, b, ab);
        sink.vertex(bx + sx, by + sy, bz + sz, 1f, 1f, r, g, b, ab);
        sink.vertex(ax + sx, ay + sy, az + sz, 0f, 1f, r, g, b, aa);
        return true;
    }
}
