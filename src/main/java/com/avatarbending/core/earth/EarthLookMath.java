package com.avatarbending.core.earth;

/**
 * Pure numbers behind {@code EarthLook}: how hard the camera shakes for a rock of a given mass, how
 * far it is felt, and how many grains a plume carries. Mass is in blocks-worth of rock: a full block
 * is 1, a rock drawn at 0.6 scale is 0.6^3 = 0.216, a fused compression rock a little over 1.
 */
public final class EarthLookMath {
    /** Strongest shake an earth effect asks for (a camera impulse of 0.4 is "a big impact"). */
    public static final float MAX_SHAKE = 0.5f;
    public static final float MIN_SHAKE = 0.06f;
    public static final float MAX_SHAKE_RADIUS = 18f;

    /** Dust puffs live this many ticks (0.55 s): the rock and the ring are the readable part. */
    public static final int DUST_LIFE_TICKS = 11;
    /** Hard ceiling for any dust puff's life, ticks (0.6 s). */
    public static final int MAX_DUST_LIFE_TICKS = 12;
    /** Dust never rises higher than this above the floor (below the knee of a standing caster). */
    public static final double MAX_DUST_HEIGHT = 0.45;
    /** Largest dust sprite scale: a puff, not a wall. */
    public static final float MAX_DUST_SCALE = 1.5f;
    /** Share of the old puff count that is kept. */
    public static final float DUST_COUNT_FACTOR = 0.5f;
    /** A dust cloud on a creature that is hit is this fraction of a cloud on the ground. */
    public static final float TARGET_CLOUD_FACTOR = 0.5f;

    /** A rock shield slab breaking on a creature leaves this fraction of an ordinary rock hit's dust. */
    public static final float SLAB_DUST_FACTOR = 0.5f;
    /** Life (ticks, 0.4 s) of the dust a breaking slab leaves: it must clear before the next target is in view. */
    public static final int SLAB_DUST_LIFE_TICKS = 8;
    /** Rock chunks a rock shield slab breaks into on impact (3 to 4 read as separate pieces). */
    public static final int SLAB_CHUNKS = 4;

    /** Slabs a thrown boulder is cut into by an air crescent: 2 for a small rock, 4 for a full block (fight feel 2.4, earth 3-4 slabs). */
    public static final int SPLIT_MIN_SLABS = 2;
    public static final int SPLIT_MAX_SLABS = 4;

    /** Face size (blocks) of a cut slab on its two long axes, and its thickness range across the cut. */
    public static final float SLAB_FACE = 0.85f;
    public static final float SLAB_THICK_MIN = 0.25f, SLAB_THICK_MAX = 0.30f;

    /** Thickness of slab number {@code i}: varies a little within {@link #SLAB_THICK_MIN}..{@link #SLAB_THICK_MAX}. */
    public static float slabThickness(int i) {
        return SLAB_THICK_MIN + (SLAB_THICK_MAX - SLAB_THICK_MIN) * ((Math.floorMod(i, 3)) / 2f);
    }

    private EarthLookMath() {}

    /** How many slabs a rock drawn at {@code renderScale} splits into: 2 under 0.7, 3 under 1.0, else 4. */
    public static int splitSlabs(float renderScale) {
        float s = finite(renderScale);
        return s < 0.7f ? SPLIT_MIN_SLABS : s < 1.0f ? SPLIT_MIN_SLABS + 1 : SPLIT_MAX_SLABS;
    }

    /**
     * Launch velocities {x, y, z} of {@code n} slabs of a rock cut ACROSS its line of flight ({@code dx}, {@code dz}): the pieces
     * alternate left and right of the cut and fly apart sideways (each pair wider than the last), carried a little on
     * along the line, all lifted. No two pieces share a velocity.
     */
    public static double[][] splitVelocities(double dx, double dz, int n) {
        double len = Math.sqrt(dx * dx + dz * dz);
        double fx = len < 1e-6 ? 0.0 : dx / len, fz = len < 1e-6 ? 1.0 : dz / len;
        double sx = -fz, sz = fx;
        int count = Math.max(1, n);
        double[][] out = new double[count][];
        for (int i = 0; i < count; i++) {
            double dir = i % 2 == 0 ? 1.0 : -1.0;
            double side = dir * (0.22 + 0.1 * (i / 2));
            double fwd = 0.08 + 0.03 * (i % 3);
            out[i] = new double[]{fx * fwd + sx * side, 0.22 + 0.05 * (i % 2), fz * fwd + sz * side};
        }
        return out;
    }

    /** Dust puffs a breaking slab asks for when an ordinary rock hit asks {@code base}: half, at least 1. */
    public static int slabDust(int base) {
        return Math.max(1, Math.round(Math.max(0, base) * SLAB_DUST_FACTOR));
    }

    /**
     * Launch velocities {x, y, z} of {@code n} chunks thrown off a slab that was travelling along the horizontal
     * direction ({@code dx}, {@code dz}): fanned across the line (a spread of side speeds) and carried forward a
     * little, all thrown upward. Every chunk differs in side speed, so no two overlap.
     */
    public static double[][] chunkVelocities(double dx, double dz, int n) {
        double len = Math.sqrt(dx * dx + dz * dz);
        double fx = len < 1e-6 ? 0.0 : dx / len, fz = len < 1e-6 ? 1.0 : dz / len;
        double sx = -fz, sz = fx;
        int count = Math.max(1, n);
        double[][] out = new double[count][];
        for (int i = 0; i < count; i++) {
            double side = (i - (count - 1) / 2.0) * 0.16;
            double fwd = 0.12 + 0.05 * (i % 2);
            out[i] = new double[]{fx * fwd + sx * side, 0.3 + 0.06 * (i % 2), fz * fwd + sz * side};
        }
        return out;
    }

    /**
     * {@code n + 1} evenly spaced {x, z} points from (x0, z0) to (x1, z1), both ends included: where the
     * dust of a skid line is laid along an edge. {@code n} below 1 gives the two ends.
     */
    public static double[][] skidLine(double x0, double z0, double x1, double z1, int n) {
        int parts = Math.max(1, n);
        double[][] out = new double[parts + 1][];
        for (int i = 0; i <= parts; i++) {
            double t = i / (double) parts;
            out[i] = new double[]{x0 + (x1 - x0) * t, z0 + (z1 - z0) * t};
        }
        return out;
    }

    /** Puffs for a dust effect that used to send {@code base}: half, at least 1. */
    public static int dustCount(int base) {
        return Math.max(1, Math.round(Math.max(0, base) * DUST_COUNT_FACTOR));
    }

    /** Life of a dust puff asked to live {@code wanted} ticks: never above {@link #MAX_DUST_LIFE_TICKS}. */
    public static int dustLife(int wanted) {
        return Math.max(1, Math.min(Math.max(1, wanted), MAX_DUST_LIFE_TICKS));
    }

    /** Sprite scale for a puff asked to be {@code wanted}: capped at {@link #MAX_DUST_SCALE}. */
    public static float dustScale(float wanted) {
        return Math.max(0.3f, Math.min(finite(wanted), MAX_DUST_SCALE));
    }

    /**
     * Height a dust puff is allowed at: {@code y} pulled down to at most {@link #MAX_DUST_HEIGHT} above
     * {@code floorY} (and never below the floor), so no dust is ever born at a caster's waist or chest.
     */
    public static double dustHeight(double y, double floorY) {
        double hi = floorY + MAX_DUST_HEIGHT;
        double v = Double.isFinite(y) ? y : floorY;
        return Math.max(floorY + 0.05, Math.min(v, hi));
    }

    /** Mass of a rock drawn at {@code scale} (1 = a full block), in blocks-worth. */
    public static float massOfScale(float scale) {
        float s = finite(scale);
        return Math.max(0f, s * s * s);
    }

    /** Camera shake strength 0..1 for {@code mass}: a pebble barely shakes, a full block thumps. */
    public static float shakeStrength(float mass) {
        float m = Math.max(0f, finite(mass));
        return Math.max(MIN_SHAKE, Math.min(MAX_SHAKE, 0.08f + 0.30f * m));
    }

    /** Blocks away the shake is still felt: heavier rock carries further. */
    public static float shakeRadius(float mass) {
        float m = Math.max(0f, finite(mass));
        return Math.max(5f, Math.min(MAX_SHAKE_RADIUS, 5f + 10f * m));
    }

    /** A stomp is a heavy thing by the bender's own weight: shake for a stomp of {@code power} 0..1. */
    public static float stompShake(float power) {
        return shakeStrength(0.1f + 0.9f * clamp01(power));
    }

    /** {@code base} grains grown with {@code power} 0..1 (up to 2x), at least 1. */
    public static int grains(int base, float power) {
        return Math.max(1, Math.round(base * (1f + clamp01(power))));
    }

    public static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, finite(v)));
    }

    private static float finite(float v) {
        return Float.isFinite(v) ? v : 0f;
    }
}
