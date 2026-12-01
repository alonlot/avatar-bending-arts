package com.avatarbending.primitive.earth;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.ColorRamp.Stop;
import com.avatarbending.primitive.VfxRamp;

/**
 * Earth's colour ramps for the VFX sprites (dust, debris, smoke): the toolkit's sprites are
 * greyscale and take ALL their colour from a ramp, and a ramp is one of a fixed set on the wire, so
 * "tint the dust with the block" means picking the nearest of these four from the block's map
 * colour ({@link #forMapColour}). Wire ids 4-7 are the ones reserved for earth (see VfxRamp). Every
 * ramp starts and ends at alpha 0 and is opaque enough to read on a pale floor. Pure.
 */
public final class EarthRamps {
    /** Brown dirt, terracotta, mud: warm mid brown. */
    public static final ColorRamp DIRT = ramp(0.50f, 0.38f, 0.26f);
    /** Grey stone, gravel, andesite, cobble: neutral mid grey. */
    public static final ColorRamp STONE = ramp(0.52f, 0.52f, 0.53f);
    /** Deepslate, basalt, blackstone, obsidian: dark blue-grey. */
    public static final ColorRamp DARK = ramp(0.27f, 0.27f, 0.30f);
    /** Sand, sandstone, end stone: pale yellow-tan. */
    public static final ColorRamp SAND = ramp(0.78f, 0.69f, 0.46f);

    /** Palette anchors the map colour is matched to: dirt, stone, dark, sand (VfxRamp's own static
     *  init reads this class, so the VfxRamp constants are only touched inside {@link #forMapColour}). */
    private static final int[] ANCHORS = {0x7F6249, 0x858585, 0x3F3F46, 0xD6C58F};

    private EarthRamps() {}

    private static ColorRamp ramp(float r, float g, float b) {
        return new ColorRamp(
                new Stop(0.00f, r, g, b, 0.00f),
                new Stop(0.10f, r, g, b, 0.80f),
                new Stop(0.55f, r * 0.94f, g * 0.94f, b * 0.94f, 0.55f),
                new Stop(1.00f, r * 0.85f, g * 0.85f, b * 0.85f, 0.00f));
    }

    /** The earth ramp whose colour is nearest {@code rgb} (0xRRGGBB, e.g. a MapColor's col). */
    public static VfxRamp forMapColour(int rgb) {
        int r = (rgb >> 16) & 0xFF, g = (rgb >> 8) & 0xFF, b = rgb & 0xFF;
        int best = 0;
        long bestD = Long.MAX_VALUE;
        for (int i = 0; i < ANCHORS.length; i++) {
            int dr = r - ((ANCHORS[i] >> 16) & 0xFF), dg = g - ((ANCHORS[i] >> 8) & 0xFF), db = b - (ANCHORS[i] & 0xFF);
            long d = (long) dr * dr + (long) dg * dg + (long) db * db;
            if (d < bestD) { bestD = d; best = i; }
        }
        return switch (best) {
            case 0 -> VfxRamp.EARTH_DIRT;
            case 1 -> VfxRamp.EARTH_STONE;
            case 2 -> VfxRamp.EARTH_DARK;
            default -> VfxRamp.EARTH_SAND;
        };
    }
}
