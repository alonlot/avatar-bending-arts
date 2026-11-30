package com.avatarbending.primitive.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.primitive.air.AirRipple.*;
import static org.junit.jupiter.api.Assertions.*;

class AirRippleTest {

    @Test
    void frontsStartOneAfterAnotherAndAllEndWithinTheLifetime() {
        assertTrue(visible(progress(0, 0f)), "the first front starts at once");
        assertFalse(visible(progress(1, 0f)), "the second waits its turn");
        assertTrue(visible(progress(1, WAVE_DELAY_TICKS)));
        for (int w = 0; w < WAVES; w++) {
            assertFalse(visible(progress(w, LIFETIME_TICKS + 0.01f)), "front " + w + " is gone after the lifetime");
        }
        assertEquals(1f, progress(WAVES - 1, LIFETIME_TICKS), 1e-6f, "the last front ends exactly at the lifetime");
    }

    @Test
    void aFrontSwellsOutwardAndNeverShrinks() {
        assertEquals(START_RADIUS, radius(0f), 1e-6f);
        assertEquals(END_RADIUS, radius(1f), 1e-6f);
        float last = radius(0f);
        for (int i = 1; i <= 20; i++) {
            float r = radius(i / 20f);
            assertTrue(r >= last, "monotonic outward");
            last = r;
        }
        assertEquals(END_RADIUS, radius(5f), 1e-6f, "clamped");
    }

    @Test
    void alphaFadesInThenOutAndIsBounded() {
        assertEquals(0f, alpha(0f, 1f, 0), 1e-6f, "invisible at birth (fades in)");
        assertEquals(0f, alpha(1f, 1f, 0), 1e-6f, "invisible at the end");
        assertTrue(alpha(0.2f, 1f, 0) > alpha(0.8f, 1f, 0), "fades as it spreads");
        assertTrue(alpha(0.2f, 1f, 0) > alpha(0.2f, 0f, 0), "a strong sense draws brighter");
        assertTrue(alpha(0.2f, 0f, 0) > 0.2f, "a faint sense is still readable");
        assertTrue(alpha(0.2f, 1f, 1) < alpha(0.2f, 1f, 0), "each echo is fainter");
        assertTrue(alpha(0.15f, 99f, 0) <= 1f);
        assertEquals(alpha(0.3f, 0f, 0), alpha(0.3f, Float.NaN, 0), 1e-6f, "NaN intensity reads as faintest");
        assertEquals(0f, alpha(-0.1f, 1f, 0), 1e-6f);
    }

    @Test
    void projectilesDrawSharperThanMobs() {
        assertTrue(halfWidthDegrees(0.5f, true) < halfWidthDegrees(0.5f, false));
        assertTrue(thickness(0f, true) < thickness(0f, false));
        assertTrue(thickness(1f, false) < thickness(0f, false), "thins as it spreads");
    }

    @Test
    void edgeFalloffPeaksInTheMiddle() {
        assertEquals(1f, edgeFalloff(0f, 20f), 1e-6f);
        assertTrue(edgeFalloff(5f, 20f) > edgeFalloff(15f, 20f));
        assertEquals(edgeFalloff(-7f, 20f), edgeFalloff(7f, 20f), 1e-6f, "symmetric");
        assertEquals(0f, edgeFalloff(20f, 20f), 1e-6f);
        assertEquals(0f, edgeFalloff(1f, 0f), 1e-6f);
    }

    @Test
    void screenConventionAheadIsUpRightIsRightBehindIsDown() {
        assertEquals(0f, screenX(0f, 10f), 1e-5f);
        assertEquals(-10f, screenY(0f, 10f), 1e-5f, "ahead is above the crosshair");
        assertEquals(10f, screenX(90f, 10f), 1e-5f, "positive relative yaw (right) is screen +x");
        assertEquals(10f, screenY(180f, 10f), 1e-5f, "behind is below the crosshair");
        assertEquals(-10f, screenX(-90f, 10f), 1e-5f);
    }
}
