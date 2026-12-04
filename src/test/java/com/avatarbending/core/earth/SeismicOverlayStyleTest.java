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
    void ringsAreWhiteAndFiguresOnlyKeepAFaintTint() {
        for (SeismicFidelity f : SeismicFidelity.values()) assertArrayEquals(new float[]{1f, 1f, 1f}, SeismicOverlayStyle.ringRgb(f));
        float[] c = SeismicOverlayStyle.rgb(SeismicMarker.CAVITY);
        assertTrue(c[0] > 0.9f && c[1] > 0.9f && c[2] > 0.9f, "the cavity box is a white wire");
        float[] h = SeismicOverlayStyle.rgb(SeismicMarker.HOSTILE);
        assertTrue(h[1] > 0.5f && h[2] > 0.5f, "a hostile is only faintly red");
    }

    @Test
    void aTapGreysTheWorldSixtyPercentForAboutAHalfSecond() {
        assertEquals(0f, SeismicOverlayStyle.greyOut(-3f));
        assertEquals(0.6f, SeismicOverlayStyle.greyOut(SeismicOverlayStyle.GREY_RAMP_TICKS + 5f), 1e-6);
        assertEquals(0f, SeismicOverlayStyle.greyOut(SeismicOverlayStyle.GREY_RAMP_TICKS + SeismicOverlayStyle.GREY_HOLD_TICKS
                + SeismicOverlayStyle.GREY_FADE_TICKS), 1e-6);
        assertTrue(SeismicOverlayStyle.GREY_HOLD_TICKS >= 10 && SeismicOverlayStyle.GREY_HOLD_TICKS <= 14);
    }

    @Test
    void brightBandsClimbABodyThenTheHeadGlows() {
        float max = 0f, min = 1f;
        for (int i = 0; i <= 100; i++) {
            float v = SeismicOverlayStyle.bandBrightness(i / 100f, 3, 0f);
            max = Math.max(max, v);
            min = Math.min(min, v);
        }
        assertEquals(1f, max, 0.02f, "a band is bright white");
        assertEquals(SeismicOverlayStyle.BODY_GREY, min, 1e-6, "the body is grey between the bands");
        // the climb takes 16 ticks (0.8 s): the lead band is low early and high late
        assertTrue(SeismicOverlayStyle.BAND_CLIMB_TICKS == 16);
        assertTrue(peakIn(2) < peakIn(8) && peakIn(8) < peakIn(14), "bands move up");
        // then the head glows
        assertTrue(SeismicOverlayStyle.bandBrightness(0.95f, 17, 0f) > 0.9f, "head glows after the climb");
        assertEquals(SeismicOverlayStyle.BODY_GREY, SeismicOverlayStyle.bandBrightness(0.3f, 18, 0f), 1e-6, "legs are grey then");
    }

    private static float peakIn(int tick) {
        float best = -1f, bv = 0f;
        for (int i = 0; i <= 200; i++) {
            float h = i / 200f;
            float v = SeismicOverlayStyle.bandBrightness(h, tick, 0f);
            if (v > bv) { bv = v; best = h; }
        }
        return best;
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
        assertEquals(SeismicOverlayStyle.MAX_RING_RADIUS * 0.6f, SeismicOverlayStyle.ringReach(SeismicFidelity.DEGRADED), 1e-6,
                "boots shorten the rings");
        assertEquals(0f, SeismicOverlayStyle.ringReach(SeismicFidelity.NONE), 1e-6, "no rings when the feet feel nothing");
        assertEquals(SeismicOverlayStyle.RING_COUNT, SeismicOverlayStyle.ringRadii(30, 0f, reach).length, "one pulse of rings at once");
        float[] first = SeismicOverlayStyle.ringRadii(30, 0f, reach);
        for (int i = 1; i < first.length; i++) assertEquals(SeismicOverlayStyle.RING_SPACING, first[i - 1] - first[i], 1e-4, "spaced 1 block");
        float[] later = SeismicOverlayStyle.ringRadii(65, 0f, reach);
        assertTrue(later.length > SeismicOverlayStyle.RING_COUNT && later.length <= 2 * SeismicOverlayStyle.RING_COUNT, "two pulses in flight at once");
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

    @Test
    void theStompRingStartsOutsideTheCasterAndSpreadsThenFades() {
        float reach = 8f;
        assertEquals(SeismicOverlayStyle.STOMP_RING_START, SeismicOverlayStyle.stompRingRadius(0f, reach), 1e-6,
                "it leaves outside the caster's feet, not from under the body");
        assertTrue(SeismicOverlayStyle.STOMP_RING_START >= 0.9f);
        assertEquals(reach, SeismicOverlayStyle.stompRingRadius(SeismicOverlayStyle.STOMP_RING_TICKS, reach), 1e-5);
        assertEquals(reach, SeismicOverlayStyle.stompRingRadius(500f, reach), 1e-5, "never past the reach");
        float prev = 0f;
        for (int a = 0; a <= SeismicOverlayStyle.STOMP_RING_TICKS; a++) {
            float r = SeismicOverlayStyle.stompRingRadius(a, reach);
            assertTrue(r >= prev, "monotonic");
            prev = r;
        }
        assertTrue(SeismicOverlayStyle.stompRingRadius(3f, reach) - 1f > (reach - 1f) * 0.3f, "fast out of the foot");
        assertEquals(1f, SeismicOverlayStyle.stompRingAlpha(0f), 1e-6);
        assertEquals(0f, SeismicOverlayStyle.stompRingAlpha(SeismicOverlayStyle.STOMP_RING_TICKS), 1e-6);
        assertEquals(0.4f, SeismicOverlayStyle.ringWidth(0f), 1e-6, "the show's crisp line is about 0.4 block");
        assertTrue(SeismicOverlayStyle.ringWidth(10f) > SeismicOverlayStyle.ringWidth(2f), "wider as it spreads");
    }

    @Test
    void theHeartbeatRingsFollowTheBeatLubThenDub() {
        // 60 bpm = one beat every 20 ticks.
        assertEquals(0f, SeismicOverlayStyle.beatPhase(0, 7, 0f), 1e-6);
        assertEquals(SeismicOverlayStyle.beatPhase(60, 3, 0f), SeismicOverlayStyle.beatPhase(60, 23, 0f), 1e-5, "periodic");
        assertEquals(0.5f, SeismicOverlayStyle.beatPhase(60, 10, 0f), 1e-5);
        // 120 bpm beats twice as often as 60 bpm.
        assertEquals(SeismicOverlayStyle.beatPhase(120, 5, 0f), SeismicOverlayStyle.beatPhase(60, 10, 0f), 1e-5);
        assertEquals(0f, SeismicOverlayStyle.beatRingProgress(0f, 0f, 0.3f), 1e-6, "the lub ring starts at the beat");
        assertEquals(-1f, SeismicOverlayStyle.beatRingProgress(0.1f, 0.22f, 0.3f), "the dub has not started");
        assertEquals(0.5f, SeismicOverlayStyle.beatRingProgress(0.37f, 0.22f, 0.3f), 1e-5);
        assertEquals(-1f, SeismicOverlayStyle.beatRingProgress(0.6f, 0.22f, 0.3f), "and is gone again");
        int lubTicks = 0, dubTicks = 0, both = 0;
        for (int t = 0; t < 20; t++) {
            float p = SeismicOverlayStyle.beatPhase(60, t, 0f);
            boolean lub = SeismicOverlayStyle.beatRingProgress(p, 0f, 0.3f) >= 0f;
            boolean dub = SeismicOverlayStyle.beatRingProgress(p, 0.22f, 0.3f) >= 0f;
            if (lub) lubTicks++;
            if (dub) dubTicks++;
            if (lub && dub) both++;
        }
        assertEquals(6, lubTicks, "a lub ring lives 0.3 of the beat");
        assertEquals(6, dubTicks, "and so does the dub");
        assertTrue(both >= 1 && both < 6, "the dub starts while the lub is still spreading");
    }

    @Test
    void revealDelaysMatchTheStompLandings() {
        assertTrue(SeismicOverlayStyle.REVEAL_HEART_TICKS < SeismicOverlayStyle.REVEAL_TOGGLE_TICKS);
        assertTrue(SeismicOverlayStyle.REVEAL_TOGGLE_TICKS < SeismicOverlayStyle.REVEAL_PROBE_TICKS);
    }
}
