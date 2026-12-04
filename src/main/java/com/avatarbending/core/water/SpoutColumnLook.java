package com.avatarbending.core.water;

/**
 * The look numbers of the water spout column (#11 Water Spout, primary): a solid, pale, twisting column about 1.1
 * blocks thick with three thin white spiral streaks and a flat splash ring at its foot. Colours are 0xRRGGBB.
 * Pure: no Minecraft types, JUnit-tested; {@code WaterBodyRenderer.column} draws it.
 */
public final class SpoutColumnLook {
    private SpoutColumnLook() {}

    /** Shade side, body (low to high) and highlight (low to high) of the show's spout. */
    public static final int SHADE_RGB = 0x2D6874;
    public static final int BODY_LO_RGB = 0x74BAC6, BODY_HI_RGB = 0x8ED4DD;
    public static final int HIGHLIGHT_LO_RGB = 0xB3D9DB, HIGHLIGHT_HI_RGB = 0xD3E9EB;
    public static final int STREAK_RGB = 0xD3E9EB;
    public static final int STREAK_COUNT = 3;
    /** Streak ribbon width (blocks). */
    public static final double STREAK_WIDTH = 0.06;
    /** Radius of the flat splash ring at the foot, and how wide its band is. */
    public static final double SPLASH_RING_RADIUS = 1.2, SPLASH_RING_BAND = 0.3;
    /** Head-on opacity of the column body (solid, not see-through). */
    public static final float BODY_ALPHA = 0.93f;
    /** Spiral turns of a streak: one turn per this many blocks of height. */
    public static final double BLOCKS_PER_TURN = 1.6;

    /** Column radius at height fraction {@code f} (0 foot, 1 crown): ~0.55 (1.1 thick) with a small flare at the foot. */
    public static double radiusAt(double f) {
        double c = Math.max(0, Math.min(1, f));
        return 0.55 + 0.2 * Math.exp(-c * 9.0) + 0.03 * Math.exp(-(1 - c) * 12.0);
    }

    /** Thickness (diameter) of the column's shaft at mid height. */
    public static double thickness() { return 2 * radiusAt(0.5); }

    private static int lerp(int a, int b, double t) {
        int r = (int) Math.round((a >> 16 & 255) * (1 - t) + (b >> 16 & 255) * t);
        int g = (int) Math.round((a >> 8 & 255) * (1 - t) + (b >> 8 & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return r << 16 | g << 8 | bl;
    }

    /** Surface colour for a light level {@code l} (0 turned from the light .. 1 facing it): shade, body, then highlight. */
    public static int colourAt(double l) {
        double x = Math.max(0, Math.min(1, l));
        if (x < 0.35) return lerp(SHADE_RGB, BODY_LO_RGB, x / 0.35);
        if (x < 0.7) return lerp(BODY_LO_RGB, BODY_HI_RGB, (x - 0.35) / 0.35);
        return lerp(HIGHLIGHT_LO_RGB, HIGHLIGHT_HI_RGB, (x - 0.7) / 0.3);
    }
}
