package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicOverlayStyleTest {

    @Test
    void everyKindHasItsOwnColour() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (byte k = SeismicMarker.PLAYER; k <= SeismicMarker.HEART; k++) {
            float[] c = SeismicOverlayStyle.rgb(k);
            assertEquals(3, c.length);
            for (float v : c) assertTrue(v >= 0f && v <= 1f);
            assertTrue(seen.add(c[0] + "," + c[1] + "," + c[2]), "kind " + k + " shares a colour");
        }
    }

    @Test
    void hostilesAreRedAndPassivesGreen() {
        float[] c = SeismicOverlayStyle.rgb(SeismicMarker.HOSTILE);
        assertTrue(c[0] > c[1] && c[0] > c[2]);
        float[] p = SeismicOverlayStyle.rgb(SeismicMarker.PASSIVE);
        assertTrue(p[1] > p[0] && p[1] > p[2]);
    }

    @Test
    void alphaPulsesOnClientTicksWithinItsBounds() {
        float lo = 1f, hi = 0f;
        for (int t = 0; t < SeismicOverlayStyle.PULSE_TICKS; t++) {
            float a = SeismicOverlayStyle.alpha(t, 0f);
            lo = Math.min(lo, a);
            hi = Math.max(hi, a);
        }
        assertTrue(lo >= SeismicOverlayStyle.MIN_ALPHA - 1e-4 && hi <= SeismicOverlayStyle.MAX_ALPHA + 1e-4);
        assertTrue(hi - lo > 0.3f, "the pulse must be visible");
        assertEquals(SeismicOverlayStyle.alpha(3, 0.5f), SeismicOverlayStyle.alpha(3 + SeismicOverlayStyle.PULSE_TICKS, 0.5f), 1e-5,
                "the pulse is periodic in client ticks");
    }

    @Test
    void entityBoxesStandOnTheirFeetAndCellsAreUnitCubes() {
        double[] b = SeismicOverlayStyle.bounds(new SeismicMarker(SeismicMarker.PLAYER, 10f, 64f, -5f, 0.6f, 1.8f));
        assertArrayEquals(new double[]{9.7, 64, -5.3, 10.3, 65.8, -4.7}, b, 1e-5);
        double[] cell = SeismicOverlayStyle.bounds(new SeismicMarker(SeismicMarker.CAVITY, 3.5f, 12f, 7.5f, 1f, 1f));
        assertArrayEquals(new double[]{3, 12, 7, 4, 13, 8}, cell, 1e-5);
    }

    @Test
    void ringsLeaveTheFeetEverySecondAndSpreadToTheReach() {
        float reach = SeismicOverlayStyle.ringReach(SeismicFidelity.FULL);
        assertEquals(SeismicOverlayStyle.MAX_RING_RADIUS, reach, 1e-6, "full range is capped for drawing");
        assertEquals(SeismicFidelity.DEGRADED.radius(), SeismicOverlayStyle.ringReach(SeismicFidelity.DEGRADED), 1e-6,
                "boots shorten the rings");
        assertEquals(0f, SeismicOverlayStyle.ringReach(SeismicFidelity.NONE), 1e-6, "no rings when the feet feel nothing");
        assertEquals(1, SeismicOverlayStyle.ringRadii(5, 0f, reach).length, "one ring in the first second");
        float[] later = SeismicOverlayStyle.ringRadii(65, 0f, reach);
        assertEquals(2, later.length, "two rings in flight at once");
        for (float r : later) assertTrue(r > 0f && r < reach);
        assertTrue(SeismicOverlayStyle.ringRadii(5, 0f, reach)[0] < SeismicOverlayStyle.ringRadii(15, 0f, reach)[0],
                "a ring grows");
        assertEquals(0, SeismicOverlayStyle.ringRadii(5, 0f, 0f).length);
        assertTrue(SeismicOverlayStyle.ringAlpha(1f, reach) > SeismicOverlayStyle.ringAlpha(reach * 0.9f, reach),
                "a ring fades as it spreads");
    }

    @Test
    void aPassingRingFlaresACreatureAndAHeartBeatsAtItsRate() {
        assertTrue(SeismicOverlayStyle.ringFlare(6.0, 6f) > 0.95f);
        assertTrue(SeismicOverlayStyle.ringFlare(6.0, 12f) < 0.01f);
        assertEquals(0f, SeismicOverlayStyle.heartbeat(0, 10, 0f), 1e-6, "no read, no beat");
        // 120 bpm = one beat every 10 ticks: the beat repeats with that period.
        assertEquals(SeismicOverlayStyle.heartbeat(120, 1, 0f), SeismicOverlayStyle.heartbeat(120, 11, 0f), 1e-5);
        float max = 0f, min = 1f;
        for (int t = 0; t < 10; t++) {
            for (int f = 0; f < 4; f++) {
                float v = SeismicOverlayStyle.heartbeat(120, t, f / 4f);
                max = Math.max(max, v);
                min = Math.min(min, v);
            }
        }
        assertTrue(max > 0.8f && min < 0.1f, "a visible thump between quiet spells");
    }
}
