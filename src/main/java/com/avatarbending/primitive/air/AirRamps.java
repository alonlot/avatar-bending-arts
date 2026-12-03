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
    /** Wisps, curls, vortex shells and ribbons: pale cyan-grey (the show's Book 1 air is a translucent cyan-teal, later
     *  air greyer; this sits between: #D4E8E8 at the peak), see-through (the soft sprite edges thin it further; at a
     *  lower peak small curls vanish against a pale floor). */
    public static final ColorRamp AIR = new ColorRamp(
            new Stop(0.00f, 0.86f, 0.93f, 0.93f, 0.00f),
            new Stop(0.15f, 0.83f, 0.91f, 0.91f, 0.66f),
            new Stop(0.60f, 0.78f, 0.86f, 0.86f, 0.42f),
            new Stop(1.00f, 0.74f, 0.82f, 0.82f, 0.00f));
    /** Wind streaks: the same cyan-grey hue, crisper and more opaque so a thin line still reads (peak #E0F0F0, 60-90 %). */
    public static final ColorRamp AIR_STREAK = new ColorRamp(
            new Stop(0.00f, 0.90f, 0.95f, 0.95f, 0.00f),
            new Stop(0.10f, 0.88f, 0.94f, 0.94f, 0.80f),
            new Stop(0.50f, 0.82f, 0.89f, 0.89f, 0.52f),
            new Stop(1.00f, 0.76f, 0.84f, 0.84f, 0.00f));
    /** The air blast's stream: a translucent cyan tube (show Book 1: body #9FD2E0, 45-60 % opaque). */
    public static final ColorRamp AIR_CYAN = new ColorRamp(
            new Stop(0.00f, 0.62f, 0.82f, 0.88f, 0.00f),
            new Stop(0.12f, 0.62f, 0.82f, 0.88f, 0.55f),
            new Stop(0.60f, 0.55f, 0.69f, 0.69f, 0.50f),
            new Stop(1.00f, 0.55f, 0.69f, 0.69f, 0.00f));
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
    /** A darker grey edge line beside a stream or streak, tinted slightly cyan (#93A3A4). */
    public static final ColorRamp AIR_GREY = new ColorRamp(
            new Stop(0.00f, 0.576f, 0.639f, 0.643f, 0.00f),
            new Stop(0.10f, 0.576f, 0.639f, 0.643f, 0.80f),
            new Stop(0.60f, 0.545f, 0.608f, 0.612f, 0.55f),
            new Stop(1.00f, 0.516f, 0.576f, 0.580f, 0.00f));
    /** Dust kicked up and spun at the feet: sandy tan, dense enough to read on a pale stone floor (recorder-verified). */
    public static final ColorRamp AIR_DUST = new ColorRamp(
            new Stop(0.00f, 0.80f, 0.72f, 0.58f, 0.00f),
            new Stop(0.15f, 0.66f, 0.57f, 0.43f, 0.78f),
            new Stop(0.70f, 0.60f, 0.53f, 0.42f, 0.48f),
            new Stop(1.00f, 0.60f, 0.56f, 0.48f, 0.00f));

    /** A sand-loaded column or cloud (show, Avatar State rise: mid #D8B16F, shade #A97F3E, 80-85 % opaque). */
    public static final ColorRamp AIR_SAND = new ColorRamp(
            new Stop(0.00f, 0.847f, 0.694f, 0.435f, 0.00f),
            new Stop(0.12f, 0.847f, 0.694f, 0.435f, 0.85f),
            new Stop(0.60f, 0.663f, 0.498f, 0.243f, 0.80f),
            new Stop(1.00f, 0.663f, 0.498f, 0.243f, 0.00f));

    /** Air Swipe's lens band: a solid pale cyan, #BFE3E8 at about 80 % over its whole length (the renderer tapers the ends). */
    public static final ColorRamp AIR_LENS = new ColorRamp(
            new Stop(0.00f, 0.749f, 0.890f, 0.910f, 0.00f),
            new Stop(0.10f, 0.749f, 0.890f, 0.910f, 0.80f),
            new Stop(0.80f, 0.749f, 0.890f, 0.910f, 0.80f),
            new Stop(1.00f, 0.749f, 0.890f, 0.910f, 0.00f));

    /**
     * Flat two-tone beige dust (show: #DDCAA2 and #B3A491, hard step between the two tones, 85 % opaque): the only colour of
     * air dust puffs and billow plumes in the fight pass (fight feel 1.7 / 2.4), never a grey smoke ramp.
     */
    public static final ColorRamp AIR_BEIGE = new ColorRamp(
            new Stop(0.00f, 0.867f, 0.792f, 0.635f, 0.00f),
            new Stop(0.10f, 0.867f, 0.792f, 0.635f, 0.85f),
            new Stop(0.48f, 0.867f, 0.792f, 0.635f, 0.85f),
            new Stop(0.52f, 0.702f, 0.643f, 0.569f, 0.85f),
            new Stop(0.90f, 0.702f, 0.643f, 0.569f, 0.85f),
            new Stop(1.00f, 0.702f, 0.643f, 0.569f, 0.00f));

    private AirRamps() {}
}
