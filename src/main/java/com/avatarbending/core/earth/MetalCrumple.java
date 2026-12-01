package com.avatarbending.core.earth;

/**
 * Pure math for pulled metal that visibly bends: a clean cube becomes a squashed core plus jagged
 * folded plates that offset, tilt and tighten as the deform progress goes from 0 to 1. Nothing here
 * touches the game; the renderer draws one block per piece, so the cost is {@link #PIECES} cubes.
 */
public final class MetalCrumple {
    /** Core plus folded plates drawn per bent construct. */
    public static final int PIECES = 8;
    /** Below this progress the metal is drawn as one clean cube. */
    public static final float CLEAN_BELOW = 0.02f;

    private MetalCrumple() {}

    /** Deform progress while rising: 0 at the start, {@code maxRise} when the pull completes. */
    public static float riseProgress(int done, int total, float maxRise) {
        if (total <= 0) return maxRise;
        float t = Math.max(0f, Math.min(1f, (done + 1) / (float) total));
        return clamp01(maxRise * t);
    }

    /** Deform progress in flight: keeps tightening from {@code from} to 1 over {@code ticks} ticks. */
    public static float flightProgress(float from, int modeTicks, int ticks) {
        float t = ticks <= 0 ? 1f : Math.max(0f, Math.min(1f, modeTicks / (float) ticks));
        return clamp01(from + (1f - from) * t);
    }

    public static float clamp01(float v) {
        return Float.isNaN(v) ? 0f : Math.max(0f, Math.min(1f, v));
    }

    /** Overall size of the crushed ball relative to the clean cube: shrinks to about two thirds when fully bent. */
    public static float overallScale(float progress) {
        return 1f - 0.34f * clamp01(progress);
    }

    /**
     * One piece as {@code {ox, oy, oz, rotX, rotY, rotZ, sx, sy, sz}}: offsets and sizes in units of
     * the block's draw size (from its centre, before {@link #overallScale}), rotations in degrees.
     * Piece 0 is the squashed, twisted core; the others are chunky plates (never thinner than a
     * quarter block, so each reads as a closed solid) that swing out and fold over as progress grows.
     */
    public static float[] piece(int index, float progress, int seed) {
        float p = clamp01(progress);
        if (index == 0) {
            return new float[]{0, -0.06f * p, 0, 18f * p * sign(seed, 1), 35f * p * sign(seed, 2), 14f * p,
                    0.9f - 0.3f * p, 0.9f - 0.42f * p, 0.9f - 0.3f * p};
        }
        float a = hash(seed, index, 1), b = hash(seed, index, 2), c = hash(seed, index, 3), d = hash(seed, index, 4);
        float e = hash(seed, index, 5);
        // Spread the plates around the core by index, with a random wobble, so none pile up.
        double az = (index - 1) * (2.0 * Math.PI / (PIECES - 1)) + (a - 0.5f) * 0.9;
        float el = (b - 0.5f) * 1.6f;
        float reach = (0.2f + 0.14f * c) * p;
        float cosEl = (float) Math.cos(el);
        float big = 0.42f + 0.2f * d;
        float thin = 0.25f + 0.08f * e;
        return new float[]{
                (float) Math.cos(az) * cosEl * reach, (float) Math.sin(el) * reach, (float) Math.sin(az) * cosEl * reach,
                (c - 0.5f) * 150f * p, (d - 0.5f) * 170f * p, (e - 0.5f) * 150f * p,
                big, thin + (1f - p) * 0.3f, big * (0.75f + 0.25f * e)};
    }

    private static float sign(int seed, int salt) {
        return hash(seed, 0, salt) < 0.5f ? -1f : 1f;
    }

    /** Deterministic value in [0, 1) from three ints. */
    static float hash(int seed, int index, int salt) {
        int h = seed * 73856093 ^ index * 19349663 ^ salt * 83492791;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        h ^= h >>> 15;
        return (h & 0xFFFFFF) / (float) 0x1000000;
    }
}
