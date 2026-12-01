package com.avatarbending.core.earth;

/**
 * Pure math for pulled metal that visibly bends: a clean cube becomes a squashed core plus jagged
 * folded plates that offset, tilt and tighten as the deform progress goes from 0 to 1. Nothing here
 * touches the game; the renderer draws one block per piece, so the cost is {@link #PIECES} cubes.
 */
public final class MetalCrumple {
    /** Core plus folded plates drawn per bent construct. */
    public static final int PIECES = 6;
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

    /**
     * One piece as {@code {ox, oy, oz, rotX, rotY, rotZ, sx, sy, sz}}: offsets and sizes in units of
     * the block's draw size (from its centre), rotations in degrees. Piece 0 is the squashed core.
     */
    public static float[] piece(int index, float progress, int seed) {
        float p = clamp01(progress);
        if (index == 0) {
            float squash = 1f - 0.4f * p;
            float waist = 1f + 0.18f * p;
            return new float[]{0, -0.05f * p, 0, 12f * p * sign(seed, 1), 20f * p * sign(seed, 2), 8f * p, 0.8f * waist - 0.1f * p, 0.8f * squash, 0.8f * waist - 0.1f * p};
        }
        float a = hash(seed, index, 1), b = hash(seed, index, 2), c = hash(seed, index, 3), d = hash(seed, index, 4);
        float reach = 0.18f + 0.22f * a;
        float size = 0.42f + 0.22f * b;
        float fold = 0.55f + 0.45f * p;
        return new float[]{
                (a - 0.5f) * 2f * reach * 1.2f * fold * p, (b - 0.5f) * 2f * reach * 1.0f * fold * p, (c - 0.5f) * 2f * reach * 1.2f * fold * p,
                (b - 0.5f) * 70f * p, (c - 0.5f) * 90f * p, (d - 0.5f) * 70f * p,
                size * (1f - 0.2f * p), size * (1f - 0.35f * p * d), size * (1f - 0.2f * p)};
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
