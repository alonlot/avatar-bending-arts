package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The pure maths of Flame Charge and its recoil (Plan 1D task 14). */
class FlameChargeMathTest {

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    @Test
    void aLevelDashIsPurelyHorizontalAtDashSpeedAlongTheAim() {
        double[] v = FlameChargeMath.dashVelocity(0, 0, 1);
        assertEquals(0.0, v[0], 1e-12);
        assertEquals(0.0, v[1], 1e-12);
        assertEquals(FlameChargeMath.DASH_SPEED, v[2], 1e-12);
    }

    @Test
    void theDashFollowsTheHorizontalAimInEveryDirection() {
        double[] east = FlameChargeMath.dashVelocity(1, 0, 0);
        assertEquals(FlameChargeMath.DASH_SPEED, east[0], 1e-12);
        double[] north = FlameChargeMath.dashVelocity(0, 0, -1);
        assertEquals(-FlameChargeMath.DASH_SPEED, north[2], 1e-12);
        double[] diagonal = FlameChargeMath.dashVelocity(1, 0, 1);
        assertEquals(diagonal[0], diagonal[2], 1e-12);
        assertEquals(FlameChargeMath.DASH_SPEED, Math.hypot(diagonal[0], diagonal[2]), 1e-12);
    }

    @Test
    void lookingUpGivesAtMostAHopAndTheSpeedStaysDashSpeed() {
        double[] v = FlameChargeMath.dashVelocity(0, 1, 1); // 45 degrees up
        assertEquals(FlameChargeMath.MAX_DASH_Y, v[1], 1e-12, "the lift is clamped to a hop");
        assertEquals(FlameChargeMath.DASH_SPEED, length(v), 1e-9, "and the horizontal part makes up the speed");
    }

    @Test
    void lookingDownNeverDrivesTheCasterIntoTheFloorHard() {
        double[] v = FlameChargeMath.dashVelocity(0, -1, 1);
        assertEquals(FlameChargeMath.MIN_DASH_Y, v[1], 1e-12);
        assertTrue(v[1] > -0.5);
    }

    @Test
    void lookingStraightUpOrDownHasNoHorizontalDash() {
        for (double y : new double[] {1, -1}) {
            double[] v = FlameChargeMath.dashVelocity(0, y, 0);
            assertEquals(0.0, v[0], 0.0);
            assertEquals(0.0, v[2], 0.0);
        }
    }

    @Test
    void noInputCanMakeTheDashNonFiniteOrFasterThanTheCap() {
        double[][] inputs = {
                {Double.NaN, 0, 1}, {0, Double.POSITIVE_INFINITY, 0}, {1e300, 1e300, 1e300},
                {0, 0, 0}, {-5, 7, 3}, {Double.NEGATIVE_INFINITY, 1, 1}};
        for (double[] in : inputs) {
            double[] v = FlameChargeMath.dashVelocity(in[0], in[1], in[2]);
            for (double c : v) assertTrue(Double.isFinite(c), "non-finite for " + java.util.Arrays.toString(in));
            assertTrue(length(v) <= FlameChargeMath.MAX_SPEED + 1e-9);
        }
    }

    @Test
    void theRecoilThrowsBackwardAndUpAtRecoilSpeed() {
        double[] v = FlameChargeMath.recoilVelocity(0, 0, 1); // facing +Z
        assertEquals(0.0, v[0], 1e-12);
        assertEquals(FlameChargeMath.RECOIL_LIFT, v[1], 1e-12);
        assertEquals(-FlameChargeMath.RECOIL_SPEED, v[2], 1e-12, "away from the aim");
    }

    @Test
    void theRecoilIgnoresTheLooksPitchForItsDirection() {
        double[] flat = FlameChargeMath.recoilVelocity(1, 0, 0);
        double[] up = FlameChargeMath.recoilVelocity(1, 3, 0);
        double[] down = FlameChargeMath.recoilVelocity(1, -3, 0);
        assertArrayEquals(flat, up, 1e-12);
        assertArrayEquals(flat, down, 1e-12);
        assertTrue(flat[0] < 0, "facing +X throws you toward -X");
    }

    @Test
    void theRecoilIsBoundedForAnyInput() {
        for (double[] in : new double[][] {{Double.NaN, Double.NaN, Double.NaN}, {0, 5, 0}, {1e300, 0, 1e300}}) {
            double[] v = FlameChargeMath.recoilVelocity(in[0], in[1], in[2]);
            for (double c : v) assertTrue(Double.isFinite(c));
            assertTrue(length(v) <= FlameChargeMath.MAX_SPEED + 1e-9);
        }
        assertTrue(FlameChargeMath.RECOIL_SPEED <= FlameChargeMath.MAX_SPEED);
    }

    @Test
    void theHorizontalSpeedFadesFromFullToTheEndFractionOverTheDash() {
        assertEquals(1.0, FlameChargeMath.horizontalScale(0), 1e-12);
        assertEquals(FlameChargeMath.END_SPEED_FRACTION,
                FlameChargeMath.horizontalScale(FlameChargeMath.DASH_TICKS), 1e-12);
        double previous = 2.0;
        for (int t = 0; t <= FlameChargeMath.DASH_TICKS; t++) {
            double s = FlameChargeMath.horizontalScale(t);
            assertTrue(s < previous, "strictly slowing at tick " + t);
            previous = s;
        }
        assertEquals(FlameChargeMath.END_SPEED_FRACTION, FlameChargeMath.horizontalScale(1000), 1e-12, "held past the end");
        assertEquals(1.0, FlameChargeMath.horizontalScale(-4), 1e-12);
    }

    @Test
    void aDashCoversRoughlyTheEightBlocksOfTheSpec() {
        double distance = 0;
        for (int t = 1; t <= FlameChargeMath.DASH_TICKS; t++) {
            distance += FlameChargeMath.DASH_SPEED * FlameChargeMath.horizontalScale(t);
        }
        assertTrue(distance > 7.0 && distance < 10.0, "distance " + distance);
    }

    @Test
    void theWallProbeReachesTheNextStepPlusMarginAndNeverLessThanTheMinimum() {
        assertEquals(FlameChargeMath.MIN_WALL_PROBE, FlameChargeMath.wallProbeLength(0.0), 1e-12);
        assertEquals(1.5 + FlameChargeMath.WALL_PROBE_EXTRA, FlameChargeMath.wallProbeLength(1.5), 1e-12);
        assertEquals(FlameChargeMath.MIN_WALL_PROBE, FlameChargeMath.wallProbeLength(Double.NaN), 1e-12);
    }

    @Test
    void theTrailLightsEveryOtherTickAndNeverOnTheCastTick() {
        assertFalse(FlameChargeMath.trailDue(0));
        assertFalse(FlameChargeMath.trailDue(1));
        assertTrue(FlameChargeMath.trailDue(2));
        assertFalse(FlameChargeMath.trailDue(3));
        assertTrue(FlameChargeMath.trailDue(4));
        int due = 0;
        for (int t = 0; t <= FlameChargeMath.DASH_TICKS; t++) if (FlameChargeMath.trailDue(t)) due++;
        assertTrue(due <= FlameChargeMath.TRAIL_BLOCK_CAP,
                "a whole dash never wants more fires than its block cap allows");
    }

    @Test
    void theTrailFireGoesBehindTheCasterNeverInACellTheirBoxOverlaps() {
        double hw = 0.3;
        // Standing mid-cell dashing +Z: the cell behind is z-1 (the own cell overlaps).
        assertArrayEquals(new int[] {2, 1}, FlameChargeMath.trailCell(2.5, 2.5, 0, 1, hw));
        assertArrayEquals(new int[] {3, 2}, FlameChargeMath.trailCell(2.5, 2.5, -1, 0, hw));
        assertArrayEquals(new int[] {1, 2}, FlameChargeMath.trailCell(2.5, 2.5, 1, 0, hw));
        assertArrayEquals(new int[] {2, 3}, FlameChargeMath.trailCell(2.5, 2.5, 0, -1, hw));
        // Sweep many positions and headings: the chosen cell never overlaps the caster's box and is behind.
        for (int a = 0; a < 360; a += 15) {
            double dx = Math.cos(Math.toRadians(a)), dz = Math.sin(Math.toRadians(a));
            for (double px = 2.05; px < 3.0; px += 0.2) {
                for (double pz = 2.05; pz < 3.0; pz += 0.2) {
                    int[] c = FlameChargeMath.trailCell(px, pz, dx, dz, hw);
                    assertNotNull(c);
                    boolean overlaps = c[0] < px + hw && c[0] + 1 > px - hw && c[1] < pz + hw && c[1] + 1 > pz - hw;
                    assertFalse(overlaps, "cell " + c[0] + "," + c[1] + " overlaps the caster at " + px + "," + pz
                            + " heading " + a);
                    assertTrue(Math.hypot(c[0] + 0.5 - px, c[1] + 0.5 - pz) < 3.0, "and it stays close behind the caster");
                }
            }
        }
        assertNull(FlameChargeMath.trailCell(2.5, 2.5, 0, 0, hw), "no direction, nothing is behind");
    }

    @Test
    void aStruckCreatureIsPushedAlongTheDashAndResistanceReducesIt() {
        double[] free = FlameChargeMath.targetPush(0, 1, 0.0);
        assertEquals(FlameChargeMath.TARGET_PUSH, free[2], 1e-12);
        assertEquals(FlameChargeMath.TARGET_LIFT, free[1], 1e-12);
        double[] heavy = FlameChargeMath.targetPush(0, 1, 1.0);
        assertArrayEquals(new double[] {0, 0, 0}, heavy, 1e-12, "full knockback resistance: no push");
        double[] half = FlameChargeMath.targetPush(0, 1, 0.5);
        assertEquals(free[2] * 0.5, half[2], 1e-12);
        assertArrayEquals(free, FlameChargeMath.targetPush(0, 1, -3.0), 1e-12, "resistance is clamped to 0..1");
    }
}
