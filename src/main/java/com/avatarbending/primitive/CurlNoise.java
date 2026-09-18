package com.avatarbending.primitive;

import java.util.Random;

/**
 * Divergence-free turbulence for flame particles: the curl of a Perlin potential field, so
 * particles swirl and churn instead of drifting in a straight line or converging to a point.
 * Pure maths: no Minecraft types, so it is unit-testable without a game.
 */
public class CurlNoise {
    private static final double EPSILON = 0.09;

    private final int[] perm = new int[512];

    public CurlNoise(long seed) {
        int[] p = new int[256];
        for (int i = 0; i < 256; i++) p[i] = i;
        Random rng = new Random(seed);
        for (int i = 255; i > 0; i--) {
            int j = rng.nextInt(i + 1);
            int tmp = p[i]; p[i] = p[j]; p[j] = tmp;
        }
        for (int i = 0; i < 512; i++) perm[i] = p[i & 255];
    }

    /** @return a new {vx, vy, vz} array; safe to mutate, never aliases internal state. */
    public double[] sample(double x, double y, double z, double t) {
        // Curl via central finite differences on two potential channels per axis:
        //   curl.x = d(Pz)/dy - d(Py)/dz
        //   curl.y = d(Px)/dz - d(Pz)/dx
        //   curl.z = d(Py)/dx - d(Px)/dy
        double dPz_dy = (potential(x, y + EPSILON, z, t) - potential(x, y - EPSILON, z, t)) / (2 * EPSILON);
        double dPy_dz = (potential(x, y, z + EPSILON, t) - potential(x, y, z - EPSILON, t)) / (2 * EPSILON);
        double dPx_dz = (potential(x + 5.0, y, z + EPSILON, t) - potential(x + 5.0, y, z - EPSILON, t)) / (2 * EPSILON);
        double dPz_dx = (potential(x + EPSILON, y, z + 5.0, t) - potential(x - EPSILON, y, z + 5.0, t)) / (2 * EPSILON);
        double dPy_dx = (potential(x + EPSILON, y + 9.0, z, t) - potential(x - EPSILON, y + 9.0, z, t)) / (2 * EPSILON);
        double dPx_dy = (potential(x, y + EPSILON, z + 9.0, t) - potential(x, y - EPSILON, z + 9.0, t)) / (2 * EPSILON);

        double cx = dPz_dy - dPy_dz;
        double cy = dPx_dz - dPz_dx;
        double cz = dPy_dx - dPx_dy;
        return new double[] { clamp(cx), clamp(cy), clamp(cz) };
    }

    private double clamp(double v) {
        return Math.max(-4.0, Math.min(4.0, v));
    }

    /** A single Perlin noise channel, time-shifted along a fourth pseudo-axis. */
    private double potential(double x, double y, double z, double t) {
        return perlin(x, y, z + t * 0.6);
    }

    private double perlin(double x, double y, double z) {
        int X = (int) Math.floor(x) & 255;
        int Y = (int) Math.floor(y) & 255;
        int Z = (int) Math.floor(z) & 255;
        x -= Math.floor(x);
        y -= Math.floor(y);
        z -= Math.floor(z);
        double u = fade(x), v = fade(y), w = fade(z);

        int a = perm[X] + Y, aa = perm[a] + Z, ab = perm[a + 1] + Z;
        int b = perm[X + 1] + Y, ba = perm[b] + Z, bb = perm[b + 1] + Z;

        return lerp(w,
                lerp(v,
                        lerp(u, grad(perm[aa], x, y, z), grad(perm[ba], x - 1, y, z)),
                        lerp(u, grad(perm[ab], x, y - 1, z), grad(perm[bb], x - 1, y - 1, z))),
                lerp(v,
                        lerp(u, grad(perm[aa + 1], x, y, z - 1), grad(perm[ba + 1], x - 1, y, z - 1)),
                        lerp(u, grad(perm[ab + 1], x, y - 1, z - 1), grad(perm[bb + 1], x - 1, y - 1, z - 1))));
    }

    private static double fade(double t) { return t * t * t * (t * (t * 6 - 15) + 10); }
    private static double lerp(double t, double a, double b) { return a + t * (b - a); }

    private static double grad(int hash, double x, double y, double z) {
        int h = hash & 15;
        double u = h < 8 ? x : y;
        double v = h < 4 ? y : (h == 12 || h == 14 ? x : z);
        return ((h & 1) == 0 ? u : -u) + ((h & 2) == 0 ? v : -v);
    }
}
