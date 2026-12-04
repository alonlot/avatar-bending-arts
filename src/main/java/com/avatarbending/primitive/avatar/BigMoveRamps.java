package com.avatarbending.primitive.avatar;

import com.avatarbending.primitive.ColorRamp;
import com.avatarbending.primitive.ColorRamp.Stop;

/** Colour ramps of the Avatar State's big moves (fight feel 2.5): flat whites with a pale tint, no warm tones. */
public final class BigMoveRamps {
    /** White water (show G5: a whitish stream, pale blue only at its edges). */
    public static final ColorRamp WATER_WHITE = new ColorRamp(
            new Stop(0.00f, 0.90f, 0.96f, 1.00f, 0.00f),
            new Stop(0.10f, 1.00f, 1.00f, 1.00f, 0.95f),
            new Stop(0.55f, 0.90f, 0.96f, 1.00f, 0.90f),
            new Stop(1.00f, 0.70f, 0.86f, 0.98f, 0.00f));

    /** One white stroke: the ground ring of the stone pin and the single stroke of the air dome. */
    public static final ColorRamp RING_WHITE = new ColorRamp(
            new Stop(0.00f, 0.97f, 0.98f, 1.00f, 0.00f),
            new Stop(0.10f, 0.97f, 0.98f, 1.00f, 0.95f),
            new Stop(0.60f, 0.97f, 0.98f, 1.00f, 0.90f),
            new Stop(1.00f, 0.97f, 0.98f, 1.00f, 0.00f));

    /** The translucent dome: a pale cool white at about a third opacity, so the body inside stays clear. */
    public static final ColorRamp DOME_GLASS = new ColorRamp(
            new Stop(0.00f, 0.82f, 0.93f, 0.97f, 0.00f),
            new Stop(0.12f, 0.82f, 0.93f, 0.97f, 0.34f),
            new Stop(0.80f, 0.82f, 0.93f, 0.97f, 0.34f),
            new Stop(1.00f, 0.82f, 0.93f, 0.97f, 0.00f));

    private BigMoveRamps() {}
}
