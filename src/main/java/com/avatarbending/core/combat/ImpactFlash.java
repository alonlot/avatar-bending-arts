package com.avatarbending.core.combat;

import com.avatarbending.core.Element;

/** Numbers of the impact flash (SPEC 1.4): target flash, screen flash alpha curve and colours. Pure. */
public final class ImpactFlash {
    /** The hit entity renders white this many ticks. */
    public static final int TARGET_FLASH_TICKS = 2;
    public static final int SCREEN_MIN_TICKS = 2;
    public static final int SCREEN_MAX_TICKS = 7;
    /** Peak alpha of the screen fill before the player's strength setting. */
    public static final float PEAK_ALPHA = 0.9f;
    /** A heavy hit this close to the camera flashes the screen. */
    public static final double SCREEN_RANGE = 8.0;
    /** The local player flashes when hit for at least this much, heavy or not. */
    public static final float HARD_HIT_DAMAGE = 6f;
    public static final int WHITE = 0xFFFFFF;

    private ImpactFlash() {}

    /** 2 ticks for a hit that just reaches heavy, up to 7 for the very hardest. */
    public static int screenTicks(float damage) {
        int ticks = SCREEN_MIN_TICKS + Math.round(Math.max(0f, damage - ReactionClassifier.HEAVY_FROM) / 3f);
        return Math.max(SCREEN_MIN_TICKS, Math.min(SCREEN_MAX_TICKS, ticks));
    }

    /** Whether a viewer sees the screen flash of a hit. */
    public static boolean screenFlashFor(boolean heavy, double distance, boolean viewerIsTarget, float damage) {
        if (viewerIsTarget && damage >= HARD_HIT_DAMAGE) return true;
        return heavy && distance <= SCREEN_RANGE;
    }

    /**
     * Fill alpha of a flash that lasts {@code totalTicks}, {@code age} ticks in: a flat fill that
     * is brightest on the first frame and falls linearly to nothing.
     *
     * @param strength the player's {@code flashStrength} (0 = off)
     */
    public static float alpha(float age, int totalTicks, float strength) {
        float s = Math.max(0f, Math.min(1f, strength));
        if (s <= 0f || totalTicks <= 0 || age < 0f) return 0f;
        float progress = age / totalTicks;
        if (progress >= 1f) return 0f;
        return PEAK_ALPHA * s * (1f - progress);
    }

    /** Mostly white: a quarter of the element colour. */
    public static int colorFor(Element element) {
        int tint = switch (element) {
            case FIRE -> 0xFF9A3C;
            case WATER -> 0x6FB7FF;
            case EARTH -> 0xC8A060;
            case AIR -> 0xCFF5FF;
            case NONE -> WHITE;
        };
        return mix(WHITE, tint, 0.25f);
    }

    static int mix(int a, int b, float k) {
        int r = Math.round(((a >> 16) & 255) * (1 - k) + ((b >> 16) & 255) * k);
        int g = Math.round(((a >> 8) & 255) * (1 - k) + ((b >> 8) & 255) * k);
        int bl = Math.round((a & 255) * (1 - k) + (b & 255) * k);
        return (r << 16) | (g << 8) | bl;
    }
}
