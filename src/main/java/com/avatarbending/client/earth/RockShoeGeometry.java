package com.avatarbending.client.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry of the Rock Gloves rock shoes (earth spec #9): chunky stone boot shells over the
 * caster's feet while the shoes status lasts. Boxes are in leg-local model pixels (the leg cube is
 * x -2..2, y 0..12, z -2..2; y grows down, -z is the front), so the layer draws them after
 * {@code ModelPart.translateAndRotate} of each leg.
 */
final class RockShoeGeometry {
    private RockShoeGeometry() {}

    /** Ticks the stone takes to close over the feet (0.2 s). */
    static final int FORM_TICKS = 4;

    /** The 0..1 closing progress for the number of client ticks the status has been on (negative when off). */
    static float formProgress(int statusTicks, float partialTick) {
        if (statusTicks < 0) return 0f;
        return Math.min(1f, (statusTicks + partialTick) / FORM_TICKS);
    }

    /** Stone boot on one leg: a wide sole slab, the boot body, a toe cap and an ankle cuff. Empty at progress 0. */
    static List<ArmBox> boot(float progress) {
        if (progress <= 0f) return List.of();
        float k = Math.min(1f, progress);
        float[][] raw = {
                {-2.9f, 10.5f, -4.0f, 5.8f, 1.9f, 7.0f},  // sole slab, a little longer than the foot
                {-2.7f, 7.6f, -2.8f, 5.4f, 3.6f, 5.6f},   // boot body
                {-2.5f, 9.2f, -4.6f, 5.0f, 2.4f, 2.2f},   // toe cap
                {-2.9f, 6.2f, -2.9f, 5.8f, 1.8f, 5.8f},   // ankle cuff
        };
        List<ArmBox> out = new ArrayList<>(raw.length);
        for (float[] r : raw) {
            out.add(new ArmBox(r[0], r[1], r[2], r[3], r[4], r[5]).scaledAbout(k, 0f, 12f, 0f));
        }
        return out;
    }
}
