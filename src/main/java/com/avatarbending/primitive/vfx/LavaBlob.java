package com.avatarbending.primitive.vfx;

/**
 * The shapes of lava (pure maths, no Minecraft types): the uneven profile of a rising lava spout, its
 * lumpy dome, the lumps of a thrown glob and the paths of the drops that run off or fly out of them.
 * Lava is heavy: everything here moves slowly and falls under gravity.
 */
public final class LavaBlob {
    /** Gravity the drops fall under, blocks per second squared (a little under real, so the fall can be read). */
    public static final double GRAVITY = 9.0;
    /** Drops per spout: the first {@link #DRIPS} run off its side, the rest are flung up from the top. */
    public static final int DROPS = 8, DRIPS = 4;

    private LavaBlob() {}

    /** Radius of a spout of nominal radius {@code r} at height {@code y} and angle {@code ang}: bulges that crawl up, a wide foot. */
    public static double columnRadius(double r, double y, double ang, double time) {
        double k = 1.0 + 0.10 * Math.sin(2.1 * y - 0.9 * time)
                + 0.08 * Math.sin(3 * ang + 1.4 * y + 0.5 * time)
                + 0.05 * Math.sin(5 * ang - 0.7 * time + y);
        double foot = 0.22 * Math.exp(-y * 1.8);
        return Math.max(0.6 * r, r * (k + foot));
    }

    /** How far the lumpy dome of a spout rises above its top at angle {@code ang}. */
    public static double domeHeight(double r, double ang, double time) {
        return r * (0.38 + 0.14 * Math.sin(2 * ang + 0.8 * time) + 0.08 * Math.sin(3 * ang - 0.5 * time));
    }

    /** Radius factor of a glob in the direction ({@code a, b, c}) (unit vector in its own frame): about 1, never below 0.8. */
    public static double globLump(double a, double b, double c, double time) {
        return 1.0 + 0.10 * Math.sin(3.1 * a + 1.7 * b + 0.9 * time)
                + 0.07 * Math.sin(4.3 * c - 2.2 * a - 0.6 * time) + 0.05 * Math.sin(5.0 * b + 3.0 * c);
    }

    /** Seconds one drop of a spout takes from forming to gone. */
    public static double dropPeriod(int i) {
        return 1.1 + 0.18 * (i % 3);
    }

    /**
     * Drop {@code i} of a spout {@code len} tall and {@code r} wide at {@code time} seconds, relative to the foot:
     * {x, y, z, size 0..1}. A drip forms on the wall at a fixed spot, swells, lets go and falls; a spatter drop
     * is flung out and up from the top and falls past the wall. Size is 0 while it has not formed or has landed.
     */
    public static double[] drop(int i, double time, double r, double len) {
        double period = dropPeriod(i);
        double f = ((time / period + i * 0.37) % 1.0 + 1.0) % 1.0;
        double t = f * period;
        double ang = i * 1.9 + 0.5 + Math.floor(time / period + i * 0.37) * 0.8;
        double ca = Math.cos(ang), sa = Math.sin(ang);
        double x, y, z;
        if (i < DRIPS) {
            double y0 = Math.max(0.4, len * (0.45 + 0.13 * i));
            double hang = 0.25; // seconds it clings to the wall before it lets go
            double fall = Math.max(0, t - hang);
            double wall = columnRadius(r, y0, ang, time) + 0.03;
            x = ca * wall; z = sa * wall;
            y = y0 - 0.5 * GRAVITY * fall * fall - 0.05 * Math.min(t, hang);
            double size = Math.min(1.0, f / 0.12) * (y <= 0.05 ? 0 : 1);
            return new double[] {x, y, z, size};
        }
        double out = 0.9 + 0.35 * (i - DRIPS);
        double up = 3.2 + 0.5 * (i - DRIPS);
        y = len + 0.2 + up * t - 0.5 * GRAVITY * t * t;
        x = ca * (out * t + 0.2 * r);
        z = sa * (out * t + 0.2 * r);
        double size = Math.min(1.0, f / 0.08) * (y <= 0.05 ? 0 : 1);
        return new double[] {x, y, z, size};
    }
}
