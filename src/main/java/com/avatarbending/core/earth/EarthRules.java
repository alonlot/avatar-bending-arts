package com.avatarbending.core.earth;

/**
 * Pure sizing rules shared by the earth abilities. {@code release} is the neutral-jing release
 * multiplier (earth spec passive "Neutral jing": "releasing an ability at full Jing grants a
 * large bonus to damage, size and knockback"); it is clamped to [1, {@link #MAX_RELEASE}].
 */
public final class EarthRules {
    /** Charge at or above which the spec's "hold L" technique runs instead of the tap. */
    public static final float HOLD_THRESHOLD = 0.35f;
    public static final float MAX_RELEASE = 3f;

    private EarthRules() {}

    public static boolean held(float charge) {
        return charge >= HOLD_THRESHOLD;
    }

    public static float clampRelease(float release) {
        if (!Float.isFinite(release)) return 1f;
        return Math.max(1f, Math.min(release, MAX_RELEASE));
    }

    public static float scaled(float base, float release) {
        return base * clampRelease(release);
    }

    /** Rock Column height: 3 at a plain release, up to 6. */
    public static int columnHeight(float release) {
        return clamp(Math.round(3f * clampRelease(release)), 2, 6);
    }

    /** Earth Wall width: always odd so the wall is centred on the aim; 3 tapped, 5 held, up to 7. */
    public static int wallWidth(float charge, float release) {
        int w = clamp(Math.round((3f + 2f * clamp01(charge)) * clampRelease(release)), 3, 7);
        return (w % 2 == 0) ? Math.min(7, w + 1) : w;
    }

    /** Earth Wall height: 3 tapped (the show's cover wall stands well over the bender), 4 held, up to 5. */
    public static int wallHeight(float charge, float release) {
        return clamp(Math.round((2f + 2f * clamp01(charge)) * clampRelease(release)), 3, 5);
    }

    /** Earthquake Stomp's precise fissure length. */
    public static int fissureLength(float charge, float release) {
        return clamp(Math.round((6f + 8f * clamp01(charge)) * clampRelease(release)), 4, 16);
    }

    /** Earthquake Stomp's quake radius: 5 on foot, +3 with a war hammer (Gow), scaled by the release. */
    public static double stompRadius(boolean hammer, float release) {
        return (5.0 + (hammer ? 3.0 : 0.0)) * clampRelease(release);
    }

    /** Fissure length with a war hammer in hand: three cells longer, never past 19. */
    public static int fissureLength(float charge, float release, boolean hammer) {
        int base = fissureLength(charge, release);
        return hammer ? Math.min(19, base + 3) : base;
    }

    /** Earth bomb's blast radius: 3, doubled at the most by a full-Jing release. */
    public static float bombRadius(float release) {
        return 3f * Math.min(2f, clampRelease(release));
    }

    /** Rock Column's rut stream: number of protrusions racing toward the target. */
    public static int rutSteps(float charge, float release) {
        return clamp(Math.round((4f + 8f * clamp01(charge)) * clampRelease(release)), 4, 12);
    }

    public static int scaledTicks(int base, float release, int max) {
        return clamp(Math.round(base * clampRelease(release)), 1, max);
    }

    /**
     * Earth Fists' compression (earth spec #1 hold): how many surface chunks are squeezed into
     * the dense rock - 2 just past the hold threshold, 3 at a full hold, one more at a full-Jing
     * release (never more than 4).
     */
    public static int compressionChunks(float charge, float release) {
        float c = clamp01(charge);
        int base = c >= 0.75f ? 3 : 2;
        return clamp(base + (clampRelease(release) > 1f ? 1 : 0), 2, 4);
    }

    /**
     * Damage of the compressed rock: {@code min..max} by hold, times the share of the gathered
     * chunks actually found (a rock squeezed from fewer chunks is lighter), times the release.
     */
    public static float compressedDamage(float min, float max, float charge, int gathered, int wanted,
                                         float release) {
        float byHold = min + (max - min) * clamp01(charge);
        float share = wanted <= 0 ? 0f : Math.max(0f, Math.min(1f, gathered / (float) wanted));
        return scaled(byHold * (0.4f + 0.6f * share), release);
    }

    static float clamp01(float v) {
        return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
