package com.avatarbending.core.earth;

/**
 * Pure launch maths for a staged incoming rock (the showcase's Earth Smash take): the construct's flight
 * pulls its velocity down by {@link #GRAVITY} every tick, so a rock aimed straight at a point would drop
 * short; this gives the launch velocity that lands the flight on the point. No Minecraft types.
 */
public final class ShowcaseRockFlight {
    /** The construct's per-tick downward pull while it flies. */
    public static final double GRAVITY = 0.02;

    private ShowcaseRockFlight() {}

    /** Ticks a rock at {@code speed} blocks per tick takes to cover the horizontal distance {@code dist}. */
    public static int flightTicks(double dist, double speed) {
        if (!(speed > 0) || !Double.isFinite(dist)) return 1;
        return Math.max(1, (int) Math.round(dist / speed));
    }

    /**
     * Launch velocity (per tick) from {@code from} to {@code to} at horizontal {@code speed}, with the
     * vertical part solved so gravity brings the rock onto {@code to} after {@link #flightTicks} ticks.
     */
    public static double[] velocity(double[] from, double[] to, double speed) {
        double dx = to[0] - from[0], dz = to[2] - from[2];
        double dist = Math.hypot(dx, dz);
        int n = flightTicks(dist, speed);
        double vx = dx / n, vz = dz / n;
        // y after n ticks: sum over k=1..n of (vy - g*k) = n*vy - g*n*(n+1)/2
        double vy = ((to[1] - from[1]) + GRAVITY * n * (n + 1) / 2.0) / n;
        return new double[]{vx, vy, vz};
    }

    /** Height above the start after {@code ticks} ticks of a flight launched with vertical speed {@code vy}. */
    public static double heightAfter(double vy, int ticks) {
        return ticks * vy - GRAVITY * ticks * (ticks + 1) / 2.0;
    }
}
