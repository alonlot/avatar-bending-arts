package com.avatarbending.core.earth;

/**
 * How a thrown rock is drawn when it is not a plain cube (earth show gaps 01/11/13): a {@code ROUGH}
 * faceted rock (a tall main body, a smaller tilted cap and a side lump, all offset so the silhouette is
 * taller than wide with a pointed top) and a {@code BOULDER} (a rounded ball of stacked boxes). Boxes are
 * {@code {cx, cy, cz, sx, sy, sz, yawDeg, rollDeg}} in units of the construct's draw size, centred on the
 * rock's centre. Pure data; the renderer draws every box with the carried block's own model.
 */
public final class RockShapes {
    private RockShapes() {}

    /** The synced look of a rock (ordinals are wire values: append only). */
    public enum Look { CUBE, ROUGH, BOULDER, DISC }

    private static final double[][] ROUGH = {
            {0.00, 0.00, 0.00, 0.90, 1.20, 0.75, 10, 6},
            {0.12, 0.72, 0.02, 0.62, 0.55, 0.50, 35, -14},
            {0.40, -0.20, 0.25, 0.55, 0.65, 0.50, -20, 8},
    };

    private static final double[][] BOULDER = {
            {0, -0.36, 0, 0.60, 0.28, 0.60, 0, 0},
            {0, 0.00, 0, 1.00, 0.46, 0.62, 0, 0},
            {0, 0.00, 0, 1.00, 0.44, 0.62, 45, 0},
            {0, 0.36, 0, 0.60, 0.28, 0.60, 0, 0},
    };

    /** A thick flat disc (the show's earth bomb: about 2.2 x 2.2 x 0.6 blocks), thin along local Z. */
    private static final double[][] DISC = {
            {0, 0, 0, 1.00, 0.70, 0.27, 0, 0},
            {0, 0, 0, 0.70, 1.00, 0.26, 0, 0},
            {0, 0, 0, 0.84, 0.84, 0.25, 0, 45},
    };

    public static double[][] disc() { return copy(DISC); }

    public static double[][] rough() { return copy(ROUGH); }

    public static double[][] boulder() { return copy(BOULDER); }

    /** The boxes of {@code look}; empty for {@link Look#CUBE}. */
    public static double[][] boxes(Look look) {
        return switch (look) {
            case ROUGH -> rough();
            case BOULDER -> boulder();
            case DISC -> disc();
            case CUBE -> new double[0][];
        };
    }

    /** Wire byte to look (anything unknown is a cube). */
    public static Look fromOrdinal(int i) {
        Look[] all = Look.values();
        return i < 0 || i >= all.length ? Look.CUBE : all[i];
    }

    /** {bottom, top, width} extents (in draw-size units) over all boxes, ignoring rotation. */
    public static double[] extent(double[][] boxes) {
        double top = -1e9, bottom = 1e9, side = 0;
        for (double[] b : boxes) {
            top = Math.max(top, b[1] + b[4] / 2.0);
            bottom = Math.min(bottom, b[1] - b[4] / 2.0);
            side = Math.max(side, Math.max(Math.abs(b[0]) + b[3] / 2.0, Math.abs(b[2]) + b[5] / 2.0));
        }
        return new double[]{bottom, top, side * 2.0};
    }

    /**
     * A loose ground (sand, gravel, dirt) is thrown as a round boulder; solid rock as a rough faceted rock.
     * {@code path} is the vanilla block path of the source.
     */
    public static Look lookForSource(String path) {
        boolean loose = (path.contains("sand") && !path.contains("sandstone")) || path.contains("gravel")
                || path.contains("dirt") || path.contains("mud") || path.equals("grass_block") || path.contains("podzol")
                || path.contains("mycelium") || path.contains("clay");
        return loose ? Look.BOULDER : Look.ROUGH;
    }

    private static double[][] copy(double[][] src) {
        double[][] out = new double[src.length][];
        for (int i = 0; i < src.length; i++) out[i] = src[i].clone();
        return out;
    }
}
