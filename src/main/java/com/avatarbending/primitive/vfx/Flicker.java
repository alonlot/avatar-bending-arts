package com.avatarbending.primitive.vfx;

/**
 * Smooth 1D value noise for flicker, wobble and shake: deterministic for a given seed,
 * continuous in time, range [-1, 1]. Pure.
 */
public final class Flicker {

    private Flicker() {}

    /** Smooth noise at time {@code t} (units: one lattice step per 1.0), in [-1, 1]. */
    public static double noise(double t, long seed) {
        double fl = Math.floor(t);
        long i = (long) fl;
        double f = t - fl;
        double a = lattice(i, seed), b = lattice(i + 1, seed);
        double s = f * f * (3 - 2 * f);
        return a + (b - a) * s;
    }

    /** Two octaves of {@link #noise}, still in [-1, 1]: a livelier flicker. */
    public static double flicker(double t, long seed) {
        return (noise(t, seed) * 0.65 + noise(t * 2.7 + 13.1, seed ^ 0x5DEECE66DL) * 0.35);
    }

    private static double lattice(long i, long seed) {
        long h = i * 0x9E3779B97F4A7C15L + seed;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 32;
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }
}
