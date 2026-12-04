package com.avatarbending.core.water;

/**
 * The numbers of a clean water splash (fight-feel spec 1.7 and 2.2): a hit is a handful of big solid blobs that
 * are gone within {@link #MAX_LIFE_TICKS} ticks, with nothing left on the floor (no puddle decal, no mist, no
 * clouds of tiny droplets). Pure: no Minecraft types, JUnit-tested.
 */
public final class WaterSplashRules {
    private WaterSplashRules() {}

    public static final int MIN_BLOBS = 5;
    public static final int MAX_BLOBS = 10;
    /** A splash is gone (every blob, every mesh) within this many ticks. */
    public static final int MAX_LIFE_TICKS = 14;
    /** The blobs' nominal life; the client adds up to a third on top ({@link #maxLife}). */
    public static final int BLOB_LIFE_TICKS = 10;
    /** The flat ring on the struck surface lives this long. */
    public static final int RING_LIFE_TICKS = 6;
    /** Flat tones of one blob (body, lobe, bright edge): 2-4 per the spec. */
    public static final int BLOB_TONES = 3;
    /** A blob is at least this many blocks across (it must read at fighting distance). */
    public static final float MIN_BLOB_BLOCKS = 0.35f;
    /** A splash leaves no wet decal on the floor. */
    public static final int DECAL_TICKS = 0;

    /** Blobs of a splash of {@code power} (0..1, NaN counts as 0): {@link #MIN_BLOBS} to {@link #MAX_BLOBS}. */
    public static int blobCount(float power) {
        float p = Float.isFinite(power) ? Math.max(0f, Math.min(1f, power)) : 0f;
        return MIN_BLOBS + Math.round(p * (MAX_BLOBS - MIN_BLOBS));
    }

    /** The longest a blob can live when asked for {@code baseLife} ticks: the client adds {@code nextInt(max(1, base / 3))}. */
    public static int maxLife(int baseLife) {
        int base = Math.max(1, baseLife);
        return base + Math.max(1, base / 3) - 1;
    }

    /** Blob size in blocks for a sprite quad of {@code spriteBlocks} x {@code scale}. */
    public static float blobBlocks(float spriteBlocks, float scale) {
        return spriteBlocks * scale;
    }
}
