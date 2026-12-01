package com.avatarbending.core.creatures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The winged lemur's glide (creatures spec 3.2). */
class GlideModelTest {
    @Test
    void theMembranesOpenOnlyWhenFallingInTheAir() {
        assertTrue(GlideModel.opens(true, -0.2));
        assertFalse(GlideModel.opens(true, 0.1), "rising: no glide");
        assertFalse(GlideModel.opens(false, -0.2), "on the ground: no glide");
    }

    @Test
    void aFallIsCappedAtASlowSink() {
        double[] v = {0, -0.0, 0};
        for (int i = 0; i < 100; i++) {
            v = GlideModel.step(v[0], v[1] - 0.08, v[2], 0f); // vanilla gravity each tick
            assertTrue(v[1] >= -GlideModel.GLIDE_SINK - 1e-9, "sink capped, got " + v[1]);
        }
        assertEquals(-GlideModel.GLIDE_SINK, v[1], 1e-9);
    }

    @Test
    void theGlideDriftsForwardInTheFacingDirection() {
        double[] v = {0, -0.1, 0};
        for (int i = 0; i < 80; i++) v = GlideModel.step(v[0], v[1], v[2], 0f);
        assertEquals(0.0, v[0], 1e-6, "yaw 0 drifts along +z only");
        assertEquals(GlideModel.GLIDE_SPEED, v[2], 1e-3, "reaches the glide speed");
        double[] w = {0, -0.1, 0};
        for (int i = 0; i < 80; i++) w = GlideModel.step(w[0], w[1], w[2], 90f);
        assertEquals(-GlideModel.GLIDE_SPEED, w[0], 1e-3, "yaw 90 drifts along -x");
    }

    @Test
    void aGlideFromSixBlocksCoversSeveralBlocks() {
        double y = 6, z = 0;
        double[] v = {0, 0, 0};
        int ticks = 0;
        while (y > 0 && ticks < 400) {
            v = GlideModel.step(v[0], v[1] - 0.08, v[2], 0f);
            y += v[1];
            z += v[2];
            ticks++;
        }
        assertTrue(z > 6, "a long shallow glide (covered " + z + " blocks)");
        assertTrue(ticks > 40, "it takes a while to come down (" + ticks + " ticks)");
    }

    @Test
    void flapsGiveLiftButCannotSustainClimbing() {
        assertEquals(GlideModel.FLAP_LIFT, GlideModel.flap(-0.3), 1e-9, "a flap cancels the fall");
        assertTrue(GlideModel.flap(0.1) > GlideModel.FLAP_LIFT);
        double climb = GlideModel.maxClimb(0.08, 0.98);
        assertTrue(climb > 0.5 && climb < 3.0, "a couple of flaps lift it a little, not into the sky: " + climb);
    }
}
