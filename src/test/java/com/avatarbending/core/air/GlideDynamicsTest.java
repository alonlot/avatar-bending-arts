package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Task 11: the flight feel layered on Task 10's GliderPhysics (lift, zoom climbs, banking). */
class GlideDynamicsTest {

    private static double[] fly(double[] v, double lookX, double lookY, double lookZ, boolean updraft, int ticks) {
        for (int i = 0; i < ticks; i++) v = GlideDynamics.step(v[0], v[1], v[2], lookX, lookY, lookZ, updraft);
        return v;
    }

    private static double horizontal(double[] v) {
        return Math.hypot(v[0], v[2]);
    }

    @Test
    void aCalmGlideSettlesIntoASlowSinkAndALongGlideRatio() {
        double[] v = fly(new double[]{0, 0, 0}, 0, 0, 1, false, 200);
        assertEquals(-GliderPhysics.CALM_SINK, v[1], 1e-3, "slow steady sink");
        assertEquals(GliderPhysics.GLIDE_SPEED, horizontal(v), 1e-3, "steady forward speed");
        assertTrue(horizontal(v) / -v[1] > 4.0, "a glider, not a brick: glide ratio " + horizontal(v) / -v[1]);
    }

    @Test
    void anUpdraftLiftsTheGlider() {
        double[] v = fly(new double[]{0, -0.12, 0.55}, 0, 0, 1, true, 100);
        assertTrue(v[1] > 0.05, "rising air carries it up (vy " + v[1] + ")");
        assertEquals(GlideDynamics.UPDRAFT_CLIMB, v[1], 1e-3);
    }

    @Test
    void divingThroughAnUpdraftStillDescends() {
        double[] v = fly(new double[]{0, 0, 0.55}, 0, -0.8, 0.6, true, 100);
        assertTrue(v[1] < -0.1, "a dive beats the updraft (vy " + v[1] + ")");
    }

    @Test
    void divingTradesHeightForSpeed() {
        double[] calm = fly(new double[]{0, 0, 0}, 0, 0, 1, false, 200);
        double[] dive = fly(calm.clone(), 0, -0.7, 0.71, false, 60);
        assertTrue(horizontal(dive) > horizontal(calm) + 0.2, "faster in the dive");
        assertTrue(dive[1] < calm[1] - 0.1, "and sinking faster");
    }

    @Test
    void pullingUpAfterADiveZoomsTheGliderUp() {
        double[] v = fly(new double[]{0, 0, 0}, 0, 0, 1, false, 200);
        v = fly(v, 0, -0.7, 0.71, false, 60);
        double best = -1;
        for (int i = 0; i < 20; i++) {
            v = GlideDynamics.step(v[0], v[1], v[2], 0, 0.6, 0.8, false);
            best = Math.max(best, v[1]);
        }
        assertTrue(best > 0.02, "the stored speed becomes a climb (best vy " + best + ")");
        assertTrue(v[1] < 0, "but only for a moment: then it sinks again (vy " + v[1] + ")");
    }

    @Test
    void pullingUpWithoutSpeedNeverClimbs() {
        double[] v = fly(new double[]{0, 0, 0}, 0, 0, 1, false, 200);
        for (int i = 0; i < 200; i++) {
            v = GlideDynamics.step(v[0], v[1], v[2], 0, 0.7, 0.71, false);
            assertTrue(v[1] < 0, "no free lift: minimal lift by itself (tick " + i + ", vy " + v[1] + ")");
        }
    }

    @Test
    void theGliderTurnsTowardTheLook() {
        double[] v = fly(new double[]{0, 0, 0}, 0, 0, 1, false, 200);
        v = fly(v, 1, 0, 0, false, 60);
        assertTrue(v[0] > 0.5 && Math.abs(v[2]) < 0.05, "now flying where the player looks");
    }

    @Test
    void nonFiniteInputsStayFinite() {
        double[] v = GlideDynamics.step(Double.NaN, Double.POSITIVE_INFINITY, 0, Double.NaN, Double.NaN, 1, true);
        for (double c : v) assertTrue(Double.isFinite(c));
    }

    @Test
    void turningBanksIntoTheTurnUpToALimit() {
        assertEquals(0f, GlideDynamics.bankTarget(0f));
        assertTrue(GlideDynamics.bankTarget(4f) > 0f, "turning right banks right");
        assertTrue(GlideDynamics.bankTarget(-4f) < 0f, "turning left banks left");
        assertEquals(GlideDynamics.MAX_BANK_DEGREES, GlideDynamics.bankTarget(500f));
        assertEquals(-GlideDynamics.MAX_BANK_DEGREES, GlideDynamics.bankTarget(-500f));
        assertEquals(0f, GlideDynamics.bankTarget(Float.NaN));
    }

    @Test
    void theBankEasesRatherThanSnaps() {
        float bank = 0f;
        bank = GlideDynamics.easeBank(bank, 30f);
        assertTrue(bank > 0f && bank < 30f, "one tick moves part of the way");
        for (int i = 0; i < 60; i++) bank = GlideDynamics.easeBank(bank, 30f);
        assertEquals(30f, bank, 0.01f);
        assertEquals(0f, GlideDynamics.easeBank(Float.NaN, Float.NaN));
    }
}
