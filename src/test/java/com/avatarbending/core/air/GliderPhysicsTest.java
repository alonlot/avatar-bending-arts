package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.GliderPhysics.*;
import static org.junit.jupiter.api.Assertions.*;

class GliderPhysicsTest {

    private static double[] glide(double[] v, double lookX, double lookY, double lookZ, boolean updraft, int ticks) {
        for (int i = 0; i < ticks; i++) v = step(v[0], v[1], v[2], lookX, lookY, lookZ, updraft);
        return v;
    }

    @Test
    void theGliderNeverClimbsByItself() {
        double[] v = {0, 0, 0};
        for (int i = 0; i < 400; i++) {
            v = step(v[0], v[1], v[2], 0, 0.5, 1, true); // even looking up, even in an updraft
            assertTrue(v[1] < 0, "minimal lift: never climbs unaided (tick " + i + ", vy " + v[1] + ")");
        }
    }

    @Test
    void steadySinkStaysAboveVanillasFloatingKickThreshold() {
        double calm = glide(new double[]{0, 0, 0}, 0, 0, 1, false, 300)[1];
        double updraft = glide(new double[]{0, 0, 0}, 0, 0, 1, true, 300)[1];
        assertTrue(-updraft >= 0.03125 && -calm >= 0.03125, "never reads as floating to the server");
        assertTrue(-updraft < -calm, "an updraft sinks slower than calm air");
        assertEquals(-CALM_SINK, calm, 1e-3);
    }

    @Test
    void launchIsAnUpwardBurstThatDecays() {
        double[] v = launchVelocity(1, 0);
        assertTrue(v[1] > 0.5 && v[0] > 0, "burst up and forward");
        v = glide(v, 1, 0, 0, false, 40);
        assertTrue(v[1] < 0, "the burst is spent within two seconds");
    }

    @Test
    void theGliderSteersTowardTheLookAndDivingIsFaster() {
        double[] level = glide(new double[]{0, 0, 0}, 1, 0, 0, false, 100);
        assertEquals(GLIDE_SPEED, level[0], 1e-2, "settles at glide speed along the look");
        assertEquals(0, level[2], 1e-6);
        double[] dive = glide(new double[]{0, 0, 0}, 0.7, -0.7, 0, false, 100);
        assertTrue(dive[0] > level[0] && dive[1] < level[1], "diving trades height for speed");
    }

    @Test
    void drainIsReducedByUpdraftsAndRaisedByEnclosure() {
        float base = drainPerTick(false, false, 1f);
        assertEquals(BASE_DRAIN_PER_TICK, base, 1e-6f);
        assertTrue(drainPerTick(true, false, 1f) < base);
        assertTrue(drainPerTick(false, true, 1f) > base);
        assertTrue(drainPerTick(false, false, 0.85f) < base, "the young garb makes gliding cheaper");
        assertTrue(drainPerTick(true, false, 0.01f) > 0f, "never free");
        assertEquals(base, drainPerTick(false, false, Float.NaN), 1e-6f, "garbage clothing factor is ignored");
    }

    @Test
    void anUnaidedGlideEndsButAnUpdraftCanCarryYou() {
        float baseRegenPerTick = 0.25f; // BenderCapability's chi tick (Plan 1A), before element conditions
        assertTrue(drainPerTick(false, false, 1f) > baseRegenPerTick, "flight lasts as long as the bender's strength");
        assertTrue(drainPerTick(true, false, 1f) < baseRegenPerTick, "updrafts reduce the drain (line 137)");
    }

    @Test
    void nonFiniteInputsDoNotPoisonVelocity() {
        double[] v = step(Double.NaN, Double.POSITIVE_INFINITY, 0, Double.NaN, 0, 1, false);
        for (double c : v) assertTrue(Double.isFinite(c));
    }

    @Test
    void frontHalfIsTheLookSide() {
        assertTrue(inFrontHalf(0, 1, 0, 2));
        assertFalse(inFrontHalf(0, 1, 0, -2));
    }
}
