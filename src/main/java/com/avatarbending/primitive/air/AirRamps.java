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
    /** Wisps, curls, vortex shells and ribbons: near-white blue, low alpha. */
    public static final ColorRamp AIR = new ColorRamp(
            new Stop(0.00f, 0.95f, 0.97f, 1.00f, 0.00f),
            new Stop(0.15f, 0.86f, 0.92f, 1.00f, 0.48f),
            new Stop(0.60f, 0.80f, 0.87f, 0.97f, 0.32f),
            new Stop(1.00f, 0.76f, 0.84f, 0.95f, 0.00f));
    /** Wind streaks: the same hue, crisper and a little more opaque so a thin line still reads. */
    public static final ColorRamp AIR_STREAK = new ColorRamp(
            new Stop(0.00f, 0.95f, 0.98f, 1.00f, 0.00f),
            new Stop(0.10f, 0.90f, 0.95f, 1.00f, 0.60f),
            new Stop(0.50f, 0.84f, 0.90f, 0.98f, 0.38f),
            new Stop(1.00f, 0.78f, 0.85f, 0.95f, 0.00f));
    /** Dust kicked up and spun at the feet: pale sandy tan. */
    public static final ColorRamp AIR_DUST = new ColorRamp(
            new Stop(0.00f, 0.80f, 0.72f, 0.58f, 0.00f),
            new Stop(0.15f, 0.74f, 0.66f, 0.52f, 0.55f),
            new Stop(0.70f, 0.66f, 0.60f, 0.50f, 0.30f),
            new Stop(1.00f, 0.60f, 0.56f, 0.48f, 0.00f));

    private AirRamps() {}
}
