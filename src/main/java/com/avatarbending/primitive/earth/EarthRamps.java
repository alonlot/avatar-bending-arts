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
    public static final ColorRamp DIRT = dust(0.50f, 0.38f, 0.26f);
    /** Grey stone, gravel, andesite, cobble: neutral mid grey. */
    public static final ColorRamp STONE = dust(0.52f, 0.52f, 0.53f);
    /** Deepslate, basalt, blackstone, obsidian: dark blue-grey. */
    public static final ColorRamp DARK = ramp(0.27f, 0.27f, 0.30f);
    /** Sand, sandstone, end stone: pale yellow-tan. */
    public static final ColorRamp SAND = dust(0.78f, 0.69f, 0.46f);

    /**
     * Lavabending's molten rock: yellow-white heart at 0.12 (where a mesh's hot colour is read), deep
     * orange body at 0.5, dark red rim at 0.8, cooling to a near-black ember at the tail. Wire id 28.
     */
    public static final ColorRamp LAVA = new ColorRamp(
            new Stop(0.00f, 1.00f, 0.90f, 0.50f, 0.00f),
            new Stop(0.12f, 1.00f, 0.92f, 0.52f, 0.95f),
            new Stop(0.50f, 0.96f, 0.36f, 0.05f, 0.92f),
            new Stop(0.80f, 0.58f, 0.09f, 0.03f, 0.75f),
            new Stop(1.00f, 0.22f, 0.04f, 0.02f, 0.00f));
    /**
     * The crust that creeps over cooling lava: a dull red glow at 0.12, charcoal at 0.5, stone grey at
     * 0.8 (so a crust mesh is read as charcoal and ends the grey of the stone it becomes). Wire id 29.
     */
    public static final ColorRamp LAVA_CRUST = new ColorRamp(
            new Stop(0.00f, 0.62f, 0.14f, 0.05f, 0.00f),
            new Stop(0.12f, 0.66f, 0.16f, 0.06f, 0.92f),
            new Stop(0.50f, 0.18f, 0.16f, 0.16f, 0.92f),
            new Stop(0.80f, 0.46f, 0.46f, 0.47f, 0.85f),
            new Stop(1.00f, 0.50f, 0.50f, 0.51f, 0.00f));

    /** Palette anchors the map colour is matched to: dirt, stone, dark, sand (VfxRamp's own static
     *  init reads this class, so the VfxRamp constants are only touched inside {@link #forMapColour}). */
    private static final int[] ANCHORS = {0x7F6249, 0x858585, 0x3F3F46, 0xD6C58F};

    private EarthRamps() {}

    /** The show's dust is pale cream/khaki cartoon billows: the ground's own colour, {@link #CREAM_MIX} of the way to cream. */
    public static final float CREAM_MIX = 0.35f;
    private static final float CREAM_R = 0.95f, CREAM_G = 0.89f, CREAM_B = 0.70f; // constants: read while the ramps below build

    /** A dust ramp for a ground colour: lightened toward cream (dust reads paler than its block). */
    private static ColorRamp dust(float r, float g, float b) {
        return ramp(r + (CREAM_R - r) * CREAM_MIX, g + (CREAM_G - g) * CREAM_MIX, b + (CREAM_B - b) * CREAM_MIX);
    }

    private static ColorRamp ramp(float r, float g, float b) {
        return new ColorRamp(
                new Stop(0.00f, r, g, b, 0.00f),
                new Stop(0.10f, r, g, b, 0.92f),
                new Stop(0.55f, r * 0.94f, g * 0.94f, b * 0.94f, 0.72f),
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
