package com.avatarbending.core.earth;

/**
 * The shape and colour of Sand Spout's compacted sand: a small, dark, round ball drawn as stacked
 * boxes (a rounded silhouette from cubes). Boxes are {@code {cx, cy, cz, sx, sy, sz}} in units of the
 * construct's draw size, centred on the ball's centre and inside a unit cube.
 */
public final class CompactBallShape {
    private CompactBallShape() {}

    /** Share of the squeeze after which the cube has rounded into the ball. */
    public static final double ROUND_AT = 0.5;

    private static final double[][] BODY = {
            {0, -0.40, 0, 0.40, 0.16, 0.40},
            {0, -0.26, 0, 0.72, 0.14, 0.72},
            {0, 0.0, 0, 0.92, 0.38, 0.92},
            {0, 0.0, 0, 1.00, 0.30, 0.66},
            {0, 0.0, 0, 0.66, 0.30, 1.00},
            {0, 0.26, 0, 0.72, 0.14, 0.72},
            {0, 0.40, 0, 0.40, 0.16, 0.40},
    };

    public static double[][] body() {
        double[][] out = new double[BODY.length][];
        for (int i = 0; i < BODY.length; i++) out[i] = BODY[i].clone();
        return out;
    }

    /** True once the squeeze (0 = loose block, 1 = fully squeezed) has gone far enough to show the ball. */
    public static boolean rounded(double squeeze) {
        return squeeze >= ROUND_AT;
    }

    /** Draw scale at squeeze 0..1, easing from {@code from} down to {@code to}. */
    public static float scaleAt(double squeeze, float from, float to) {
        double t = Math.max(0.0, Math.min(1.0, squeeze));
        double e = 1.0 - (1.0 - t) * (1.0 - t);
        return (float) (from + (to - from) * e);
    }

    /** The vanilla block path (no namespace) the ball is drawn as: a darker sandstone than the sand it came from. */
    public static String darkPath(String source) {
        if (source.equals("red_sand") || source.endsWith("red_sandstone") || source.startsWith("cut_red_sandstone")) {
            return "terracotta";
        }
        if (source.equals("sand") || source.endsWith("sandstone") || source.equals("suspicious_sand")) {
            return "red_sandstone";
        }
        return source;
    }
}
