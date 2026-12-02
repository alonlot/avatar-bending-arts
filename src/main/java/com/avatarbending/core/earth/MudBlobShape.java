package com.avatarbending.core.earth;

/**
 * The shape of Mire's thrown mud: a round wet blob drawn as stacked boxes (a rounded silhouette
 * from cubes), plus the small glossy highlight boxes. Boxes are {@code {cx, cy, cz, sx, sy, sz}} in
 * units of the construct's draw size, centred on the blob's centre; the whole blob stays inside a
 * unit cube so it fits the construct's hit box.
 */
public final class MudBlobShape {
    private MudBlobShape() {}

    /** Body boxes, wide in the middle, narrowing up and down, with two crossed middle bars for the roundness. */
    private static final double[][] BODY = {
            {0, -0.40, 0, 0.36, 0.18, 0.36},
            {0, -0.27, 0, 0.66, 0.16, 0.66},
            {0, 0.0, 0, 0.88, 0.40, 0.88},
            {0, 0.0, 0, 1.00, 0.30, 0.62},
            {0, 0.0, 0, 0.62, 0.30, 1.00},
            {0, 0.27, 0, 0.66, 0.16, 0.66},
            {0, 0.40, 0, 0.36, 0.18, 0.36},
    };

    /** Specular glints on the upper front-left of the blob. */
    private static final double[][] GLOSS = {
            {-0.20, 0.16, -0.42, 0.20, 0.12, 0.06},
            {-0.30, 0.02, -0.40, 0.10, 0.10, 0.06},
    };

    public static double[][] body() {
        return copy(BODY);
    }

    public static double[][] gloss() {
        return copy(GLOSS);
    }

    /** A little wobble (a few percent) so the blob quivers in flight; {@code t} is ticks. */
    public static double wobble(double t, int axis) {
        return 1.0 + 0.045 * Math.sin(t * (0.55 + 0.17 * axis) + axis * 2.1);
    }

    private static double[][] copy(double[][] a) {
        double[][] out = new double[a.length][];
        for (int i = 0; i < a.length; i++) out[i] = a[i].clone();
        return out;
    }
}
