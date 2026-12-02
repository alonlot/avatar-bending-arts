package com.avatarbending.core.earth;

/**
 * Pure maths of the screen splatter a player sees when a mud bolus hits them: how opaque it is
 * as the blindness runs out, and where the blobs sit. Fractions of the screen, no Minecraft types.
 */
public final class MudBlindMath {
    private MudBlindMath() {}

    /** Blobs drawn on the screen. */
    public static final int BLOBS = 9;
    /** Ticks at the end of the blindness over which the mud fades off the screen. */
    public static final int FADE_TICKS = 30;
    public static final float MAX_ALPHA = 0.78f;

    /** Opacity (0..{@link #MAX_ALPHA}) with {@code remaining} ticks of blindness left: full at first, fading out. */
    public static float alpha(int remaining) {
        if (remaining <= 0) return 0f;
        float k = Math.min(1f, remaining / (float) FADE_TICKS);
        return MAX_ALPHA * k;
    }

    /** Blob {@code i}: {@code {x, y, radius}} as fractions of the screen width/height (radius of width), stable for a given seed. */
    public static float[] blob(int i, int seed) {
        int h = (i + 1) * 73856093 ^ seed * 19349663;
        h ^= h >>> 13;
        h *= 1274126177;
        h ^= h >>> 16;
        float a = ((h & 0xFF) / 255f);
        float b = (((h >>> 8) & 0xFF) / 255f);
        float c = (((h >>> 16) & 0xFF) / 255f);
        float x = 0.05f + 0.9f * a;
        float y = 0.05f + 0.9f * b;
        return new float[]{x, y, 0.07f + 0.10f * c};
    }
}
