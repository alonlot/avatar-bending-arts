package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure path of the claim sigil's glowing groove (Earth Gauntlet, earth etching) in the stone face's own
 * plane, in blocks from the face centre, and how much of it has been drawn after a given time. The groove
 * draws itself in over {@link #DRAW_TICKS} ticks. No Minecraft types.
 */
public final class EtchGroove {
    /** The groove is drawn in over this many ticks (0.5 s). */
    public static final int DRAW_TICKS = 10;

    /** The sigil: a diamond with a cross-stroke and a centre tick (u, v), one continuous line. */
    private static final double[][] PATH = {
            {-0.36, 0.0}, {0.0, -0.36}, {0.36, 0.0}, {0.0, 0.36}, {-0.36, 0.0},
            {0.36, 0.0}, {0.0, 0.0}, {0.0, -0.36}};

    private EtchGroove() {}

    /** Total arc length of the sigil, blocks. */
    public static double length() {
        double sum = 0;
        for (int i = 1; i < PATH.length; i++) sum += seg(i);
        return sum;
    }

    /** The point {@code t} (0..1) of the way along the path, as (u, v). */
    public static double[] pointAt(double t) {
        double target = clamp01(t) * length();
        for (int i = 1; i < PATH.length; i++) {
            double s = seg(i);
            if (target <= s || i == PATH.length - 1) {
                double k = s == 0 ? 0 : Math.min(1.0, target / s);
                return new double[]{PATH[i - 1][0] + (PATH[i][0] - PATH[i - 1][0]) * k,
                        PATH[i - 1][1] + (PATH[i][1] - PATH[i - 1][1]) * k};
            }
            target -= s;
        }
        return PATH[PATH.length - 1].clone();
    }

    /** Fraction (0..1) of the groove drawn {@code tick} ticks after it starts. */
    public static double drawn(int tick) {
        return clamp01(tick / (double) DRAW_TICKS);
    }

    /** Points along the path between fractions {@code from} and {@code to}, about {@code step} blocks apart. */
    public static List<double[]> samples(double from, double to, double step) {
        double a = clamp01(Math.min(from, to));
        double b = clamp01(Math.max(from, to));
        double len = (b - a) * length();
        int n = Math.max(1, (int) Math.ceil(len / Math.max(0.02, step)));
        List<double[]> out = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) out.add(pointAt(a + (b - a) * i / n));
        return out;
    }

    /**
     * Maps a face-plane point (u, v) to a world offset from the face centre for a face with outward normal
     * (nx, ny, nz) (one of them +-1): up/down faces use (x, z), north/south (x, y), east/west (z, y).
     */
    public static double[] toWorld(double u, double v, int nx, int ny, int nz) {
        if (ny != 0) return new double[]{u, 0, v};
        if (nz != 0) return new double[]{u, v, 0};
        return new double[]{0, v, u};
    }

    private static double seg(int i) {
        return Math.hypot(PATH[i][0] - PATH[i - 1][0], PATH[i][1] - PATH[i - 1][1]);
    }

    private static double clamp01(double v) {
        return Double.isFinite(v) ? Math.max(0.0, Math.min(1.0, v)) : 0.0;
    }
}
