package com.avatarbending.core.combat;

/**
 * Numbers of the clean-VFX rules (SPEC 1.7): few bold shapes, flat two-tone puffs, short lives.
 * Pure. Used by the combat effects only; element looks belong to the element lanes.
 */
public final class CleanVfx {
    public static final int SPARKS_MIN = 3;
    public static final int SPARKS_MAX = 8;
    public static final int PUFF_LIFE_MIN = 10;
    public static final int PUFF_LIFE_MAX = 55;
    public static final float PUFF_SIZE_MIN = 0.3f;
    public static final float PUFF_SIZE_MAX = 2.5f;
    /** Dust: beige body, brown rim (the DUST_LIGHT and DUST_DARK ramps). */
    public static final int DUST_LIGHT_RGB = 0xD9C49A;
    public static final int DUST_DARK_RGB = 0x8A6A44;
    public static final int AIR_STROKE_MIN = 2;
    public static final int AIR_STROKE_MAX = 4;
    public static final int FIRE_BLOOM_GONE_BY = 25;
    public static final int WATER_SPLASH_MAX_LIFE = 14;
    public static final int WATER_BLOBS_MIN = 5;
    public static final int WATER_BLOBS_MAX = 10;
    public static final int EARTH_CHUNKS_MIN = 6;
    public static final int EARTH_CHUNKS_MAX = 10;
    public static final int EARTH_SLABS_MIN = 3;
    public static final int EARTH_SLABS_MAX = 4;
    /** The knockdown slide spawns at most this many dust puffs in total. */
    public static final int SLIDE_PUFFS_MAX = 8;

    /** A ground dodge kicks up at most this many dust puffs (light body + dark rim pairs count as two). */
    public static final int DODGE_PUFFS_MAX = 4;

    /** A flat two-tone puff: a light body disc with a darker rim. */
    public record PuffSpec(int lightRgb, int darkRgb, float size, int lifetime) {}

    private CleanVfx() {}

    public static int sparkCount(int requested) { return clamp(requested, SPARKS_MIN, SPARKS_MAX); }

    public static PuffSpec dustPuff(float size, int lifetime) {
        return new PuffSpec(DUST_LIGHT_RGB, DUST_DARK_RGB,
                Math.max(PUFF_SIZE_MIN, Math.min(PUFF_SIZE_MAX, size)), clamp(lifetime, PUFF_LIFE_MIN, PUFF_LIFE_MAX));
    }

    public static int airStrokeLife(int requested) { return clamp(requested, AIR_STROKE_MIN, AIR_STROKE_MAX); }

    /** A fire bloom is gone by tick 25 at the latest. */
    public static int fireBloomLife(int requested) { return clamp(requested, 1, FIRE_BLOOM_GONE_BY); }

    public static int waterSplashLife(int requested) { return clamp(requested, 1, WATER_SPLASH_MAX_LIFE); }

    public static int waterBlobs(int requested) { return clamp(requested, WATER_BLOBS_MIN, WATER_BLOBS_MAX); }

    public static int earthChunks(int requested) { return clamp(requested, EARTH_CHUNKS_MIN, EARTH_CHUNKS_MAX); }

    public static int earthSlabs(int requested) { return clamp(requested, EARTH_SLABS_MIN, EARTH_SLABS_MAX); }

    /** Total dust puffs of one knockdown slide. */
    public static int slidePuffs(int requested) { return clamp(requested, 1, SLIDE_PUFFS_MAX); }

    /** Total dust puffs of one ground dodge. */
    public static int dodgePuffs(int requested) { return clamp(requested, 1, DODGE_PUFFS_MAX); }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
