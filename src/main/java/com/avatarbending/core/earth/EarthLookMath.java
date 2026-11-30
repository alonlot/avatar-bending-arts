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

    private EarthLookMath() {}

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
