package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ColorRampTest {

    private static final ColorRamp FIRE = new ColorRamp(
            new ColorRamp.Stop(0.00f, 1.00f, 0.95f, 0.55f, 0.00f),
            new ColorRamp.Stop(0.10f, 1.00f, 0.85f, 0.30f, 0.95f),
            new ColorRamp.Stop(0.55f, 0.98f, 0.45f, 0.08f, 0.85f),
            new ColorRamp.Stop(1.00f, 0.35f, 0.10f, 0.05f, 0.00f));

    @Test
    void exactStopReturnsThatStopsColor() {
        float[] c = FIRE.sample(0.10f);
        assertEquals(1.00f, c[0], 1e-4f);
        assertEquals(0.85f, c[1], 1e-4f);
        assertEquals(0.30f, c[2], 1e-4f);
        assertEquals(0.95f, c[3], 1e-4f);
    }

    @Test
    void interpolatesLinearlyBetweenStops() {
        float[] c = FIRE.sample(0.05f); // halfway between stop 0 and stop 1
        assertEquals(1.00f, c[0], 1e-4f);
        assertEquals(0.90f, c[1], 1e-4f);
        assertEquals(0.425f, c[2], 1e-4f);
        assertEquals(0.475f, c[3], 1e-4f);
    }

    @Test
    void clampsBeforeFirstAndAfterLastStop() {
        assertArrayEquals(FIRE.sample(0f), FIRE.sample(-5f), 1e-4f);
        assertArrayEquals(FIRE.sample(1f), FIRE.sample(5f), 1e-4f);
    }

    @Test
    void fadesOutAtBothEndsForAdditiveBlending() {
        // Additive particles that never reach alpha 0 leave a visible pop when they despawn.
        assertEquals(0f, FIRE.sample(0f)[3], 1e-4f);
        assertEquals(0f, FIRE.sample(1f)[3], 1e-4f);
    }
}
