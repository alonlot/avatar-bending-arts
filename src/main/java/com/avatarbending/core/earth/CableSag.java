package com.avatarbending.core.earth;

/** Pure geometry of the metalbending grapple cable: a hand-to-anchor line with a slight downward sag. */
public final class CableSag {
    /** Sag at the middle as a fraction of the cable length. */
    public static final double SAG_FRACTION = 0.04;
    /** The sag never exceeds this many blocks. */
    public static final double MAX_SAG = 0.8;

    private CableSag() {}

    /** Sag depth (blocks) of a cable {@code length} blocks long, scaled by {@code slack} (1 = full, 0 = taut). */
    public static double sag(double length, double slack) {
        if (!Double.isFinite(length) || length <= 0) return 0;
        double k = Double.isFinite(slack) ? Math.max(0, Math.min(slack, 1)) : 0;
        return Math.min(MAX_SAG, length * SAG_FRACTION) * k;
    }

    /**
     * {@code n} points ({@code n * 3} doubles) from {@code from} to {@code to}: the straight line lowered by a
     * parabola that peaks at {@code sag} blocks in the middle and is zero at both ends.
     */
    public static double[] points(double[] from, double[] to, int n, double sag) {
        int count = Math.max(2, n);
        double[] out = new double[count * 3];
        double drop = Double.isFinite(sag) ? Math.max(0, sag) : 0;
        for (int i = 0; i < count; i++) {
            double t = i / (double) (count - 1);
            out[i * 3] = from[0] + (to[0] - from[0]) * t;
            out[i * 3 + 1] = from[1] + (to[1] - from[1]) * t - drop * 4 * t * (1 - t);
            out[i * 3 + 2] = from[2] + (to[2] - from[2]) * t;
        }
        return out;
    }

    /**
     * Half-width in blocks of a cable that should read about {@code pixels} wide at {@code distance} blocks from a
     * camera with vertical field of view {@code fovDeg} on a screen {@code screenHeightPx} tall; never thinner than
     * {@code minHalf}.
     */
    public static double halfWidth(double pixels, double distance, double fovDeg, double screenHeightPx, double minHalf) {
        double d = Double.isFinite(distance) ? Math.max(0.5, distance) : 0.5;
        double fov = Double.isFinite(fovDeg) ? Math.max(10, Math.min(fovDeg, 170)) : 70;
        double blocksPerPixel = 2 * d * Math.tan(Math.toRadians(fov) / 2) / Math.max(1, screenHeightPx);
        return Math.max(minHalf, pixels * blocksPerPixel / 2);
    }
}
