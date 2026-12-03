package com.avatarbending.primitive.air;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.ColorRamp.Stop;

/**
 * Air's colour ramps (Plan 4B Task 4, ruling R4B-RAMP / drift E23). The air sprites are greyscale
 * (bright core, slightly darker rim), so these are the only source of their colour. Air is pale
 * white-blue and see-through: moving air, not light. Every ramp starts and ends at alpha 0
 * ({@code VfxRampTest} enforces it). Pure: no Minecraft imports.
 */
public final class AirRamps {
    /** Wisps, curls, vortex shells and ribbons: neutral off-white (the show's air is grey-white, not blue), see-through
     *  (the soft sprite edges thin it further; at a lower peak small curls vanish against a pale floor). */
    public static final ColorRamp AIR = new ColorRamp(
            new Stop(0.00f, 0.90f, 0.92f, 0.91f, 0.00f),
            new Stop(0.15f, 0.894f, 0.910f, 0.902f, 0.66f),
            new Stop(0.60f, 0.84f, 0.855f, 0.84f, 0.42f),
            new Stop(1.00f, 0.784f, 0.800f, 0.784f, 0.00f));
    /** Wind streaks: the same neutral hue, crisper and more opaque so a thin line still reads (show: 60-90 %). */
    public static final ColorRamp AIR_STREAK = new ColorRamp(
            new Stop(0.00f, 0.90f, 0.92f, 0.91f, 0.00f),
            new Stop(0.10f, 0.894f, 0.910f, 0.902f, 0.80f),
            new Stop(0.50f, 0.84f, 0.855f, 0.84f, 0.52f),
            new Stop(1.00f, 0.784f, 0.800f, 0.784f, 0.00f));
    /** Cel-shaded billow gusts: a cream-grey body fading to a darker shade tone (show: #D6D4C6 and #8E8C7E, 80-85 %). */
    public static final ColorRamp AIR_BILLOW = new ColorRamp(
            new Stop(0.00f, 0.839f, 0.831f, 0.776f, 0.00f),
            new Stop(0.12f, 0.839f, 0.831f, 0.776f, 0.85f),
            new Stop(0.60f, 0.557f, 0.549f, 0.494f, 0.80f),
            new Stop(1.00f, 0.557f, 0.549f, 0.494f, 0.00f));
    /** The scooter ball: pale teal fill, light to mid to dark (show: #A3C1BA, #82C0C0, #6F9B9C). */
    public static final ColorRamp AIR_TEAL = new ColorRamp(
            new Stop(0.00f, 0.639f, 0.757f, 0.729f, 0.00f),
            new Stop(0.15f, 0.639f, 0.757f, 0.729f, 0.75f),
            new Stop(0.55f, 0.510f, 0.753f, 0.753f, 0.75f),
            new Stop(1.00f, 0.435f, 0.608f, 0.612f, 0.00f));
    /** A darker grey edge line beside a stream or streak (show: #979589). */
    public static final ColorRamp AIR_GREY = new ColorRamp(
            new Stop(0.00f, 0.592f, 0.584f, 0.537f, 0.00f),
            new Stop(0.10f, 0.592f, 0.584f, 0.537f, 0.80f),
            new Stop(0.60f, 0.560f, 0.552f, 0.510f, 0.55f),
            new Stop(1.00f, 0.530f, 0.522f, 0.480f, 0.00f));
    /** Dust kicked up and spun at the feet: sandy tan, dense enough to read on a pale stone floor (recorder-verified). */
    public static final ColorRamp AIR_DUST = new ColorRamp(
            new Stop(0.00f, 0.80f, 0.72f, 0.58f, 0.00f),
            new Stop(0.15f, 0.66f, 0.57f, 0.43f, 0.78f),
            new Stop(0.70f, 0.60f, 0.53f, 0.42f, 0.48f),
            new Stop(1.00f, 0.60f, 0.56f, 0.48f, 0.00f));

    private AirRamps() {}
}
