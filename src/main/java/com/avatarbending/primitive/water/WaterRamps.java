package com.avatarbending.primitive.water;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.ColorRamp.Stop;

/**
 * Water's colour ramps (life fraction -> rgba). The water_drop sprite is greyscale, so these are
 * the ONLY source of its colour (1B Amendment C). The sprite generator
 * ({@code build_scripts/water/gen_water_sprites.py}) bakes shape and alpha only. Pure: no
 * Minecraft imports. Every ramp starts and ends at alpha 0 ({@code VfxRampTest} enforces it).
 */
public final class WaterRamps {
    /** Clear blue water: pale surface glint to deep blue body. */
    public static final ColorRamp WATER = new ColorRamp(
            new Stop(0.00f, 0.80f, 0.93f, 1.00f, 0.00f),
            new Stop(0.10f, 0.45f, 0.72f, 0.98f, 0.85f),
            new Stop(0.60f, 0.18f, 0.45f, 0.90f, 0.70f),
            new Stop(1.00f, 0.10f, 0.30f, 0.75f, 0.00f));
    /** Ice crystals: near-white cyan. */
    public static final ColorRamp ICE = new ColorRamp(
            new Stop(0.00f, 0.95f, 0.99f, 1.00f, 0.00f),
            new Stop(0.10f, 0.82f, 0.95f, 1.00f, 0.90f),
            new Stop(0.70f, 0.62f, 0.85f, 0.98f, 0.75f),
            new Stop(1.00f, 0.55f, 0.78f, 0.95f, 0.00f));
    /** Mist / steam: soft grey-white, low alpha. */
    public static final ColorRamp VAPOR = new ColorRamp(
            new Stop(0.00f, 0.95f, 0.97f, 1.00f, 0.00f),
            new Stop(0.20f, 0.90f, 0.93f, 0.97f, 0.45f),
            new Stop(1.00f, 0.85f, 0.88f, 0.92f, 0.00f));
    /** Healing: the spec's "silvery-blue glow". */
    public static final ColorRamp HEALING = new ColorRamp(
            new Stop(0.00f, 0.90f, 0.95f, 1.00f, 0.00f),
            new Stop(0.15f, 0.75f, 0.88f, 1.00f, 0.90f),
            new Stop(0.70f, 0.55f, 0.75f, 1.00f, 0.60f),
            new Stop(1.00f, 0.45f, 0.65f, 0.95f, 0.00f));
    /** Bloodbending: a dark, unpleasant red - nothing else in the element is this colour. */
    public static final ColorRamp BLOOD = new ColorRamp(
            new Stop(0.00f, 0.55f, 0.05f, 0.08f, 0.00f),
            new Stop(0.15f, 0.45f, 0.02f, 0.05f, 0.80f),
            new Stop(1.00f, 0.20f, 0.00f, 0.02f, 0.00f));

    /** Plantbending: dark matte moss (#252f1d to #424c3a) - the Foggy Swamp's vines, no glow. */
    public static final ColorRamp SWAMP = new ColorRamp(
            new Stop(0.00f, 0.26f, 0.30f, 0.23f, 0.00f),
            new Stop(0.12f, 0.22f, 0.28f, 0.17f, 0.95f),
            new Stop(0.65f, 0.16f, 0.22f, 0.12f, 0.90f),
            new Stop(1.00f, 0.14f, 0.18f, 0.10f, 0.00f));

    private WaterRamps() {}
}
