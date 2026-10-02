package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The swept-arc hit test of Fire Blade's L slash (Fire spec ability 7: "condensed arc that slices
 * without destroying") and the crescent the VFX draws for it. Pure maths, no game.
 */
class FireBladeArcTest {

    private static final double[] EYE = {0, 1.62, 0};
    private static final double[] FORWARD = {0, 0, 1};      // yaw 0 faces +Z
    private static final double R = FireBladeCurve.ARC_RANGE;
    private static final double YAW = FireBladeCurve.ARC_YAW_HALF_DEGREES;
    private static final double PITCH = FireBladeCurve.ARC_PITCH_HALF_DEGREES;

    /** A 0.6 x 1.8 box standing on {@code y0} centred at (x, z) - a mob-sized target. */
    private static double[][] mob(double x, double y0, double z) {
        return new double[][] {{x - 0.3, y0, z - 0.3}, {x + 0.3, y0 + 1.8, z + 0.3}};
    }

    private static boolean hits(double[] look, double[][] box) {
        return FireBladeArc.inArc(EYE, look, box[0], box[1], R, YAW, PITCH);
    }

    @Test
    void aTargetStraightAheadWithinRangeIsHit() {
        assertTrue(hits(FORWARD, mob(0, 0, 2.5)));
    }

    @Test
    void aTargetBeyondRangeIsMissed() {
        assertFalse(hits(FORWARD, mob(0, 0, R + 1.0)), "out of reach");
    }

    @Test
    void rangeIsMeasuredToTheNearestPointOfTheBoxNotItsFeet() {
        // Centre 4.2 away: the near face (3.9 away) is within the 4-block range.
        assertTrue(hits(FORWARD, mob(0, 0, 4.2)), "the box near face is inside the range");
        assertFalse(hits(FORWARD, mob(0, 0, 4.5)), "the near face (4.2) is outside");
    }

    @Test
    void aTargetBehindTheCasterIsMissed() {
        assertFalse(hits(FORWARD, mob(0, 0, -2.0)));
    }

    @Test
    void theArcIsWideSideToSideButNotAFullCircle() {
        // 45 degrees to either side, 2.5 away: inside the +-60 degree sweep.
        assertTrue(hits(FORWARD, mob(1.8, 0, 1.8)), "slashed across to one side of the look");
        assertTrue(hits(FORWARD, mob(-1.8, 0, 1.8)), "slashed across to the other side of the look");
        // Directly beside the caster (90 degrees off): outside it.
        assertFalse(hits(FORWARD, mob(2.5, 0, 0.0)), "square to the side is outside the sweep");
        assertFalse(hits(FORWARD, mob(-2.5, 0, 0.0)));
    }

    @Test
    void theYawLimitIsInsideJustBeforeItsEdgeAndOutsideJustPastIt() {
        double d = 3.0;
        double inside = Math.toRadians(YAW - 1.0);
        double outside = Math.toRadians(YAW + 1.0);
        // A point (zero-size box) on the eye-height plane at the given yaw offset.
        double[] p = {d * Math.sin(inside), EYE[1], d * Math.cos(inside)};
        double[] q = {d * Math.sin(outside), EYE[1], d * Math.cos(outside)};
        assertTrue(FireBladeArc.inArc(EYE, FORWARD, p, p, R, YAW, PITCH));
        assertFalse(FireBladeArc.inArc(EYE, FORWARD, q, q, R, YAW, PITCH));
    }

    @Test
    void thePitchLimitStopsTargetsFarAboveOrBelow() {
        double d = 3.0;
        double up = Math.toRadians(PITCH + 5.0);
        double down = Math.toRadians(-(PITCH + 5.0));
        double[] above = {0, EYE[1] + d * Math.sin(up), d * Math.cos(up)};
        double[] below = {0, EYE[1] + d * Math.sin(down), d * Math.cos(down)};
        assertFalse(FireBladeArc.inArc(EYE, FORWARD, above, above, R, YAW, PITCH));
        assertFalse(FireBladeArc.inArc(EYE, FORWARD, below, below, R, YAW, PITCH));
        double okUp = Math.toRadians(PITCH - 5.0);
        double[] nearlyAbove = {0, EYE[1] + d * Math.sin(okUp), d * Math.cos(okUp)};
        assertTrue(FireBladeArc.inArc(EYE, FORWARD, nearlyAbove, nearlyAbove, R, YAW, PITCH));
    }

    @Test
    void aTallTargetWhoseBodyReachesEyeHeightIsHitAtCloseRangeEvenWithItsFeetFarBelow() {
        // The plan's version tested the target's FEET position: a 1.8 tall mob 1 block away has its
        // feet 1.62 below the eye (58 degrees down) and was missed. The nearest point of the box is
        // at eye height, so it must be hit.
        assertTrue(hits(FORWARD, mob(0, 0, 1.0)));
    }

    @Test
    void aTargetTheEyeIsInsideIsAlwaysHit() {
        double[][] around = {{-0.5, 0.0, -0.5}, {0.5, 2.0, 0.5}};
        assertTrue(hits(FORWARD, around), "the eye is inside the box");
        assertTrue(hits(new double[] {0, 1, 0}, around), "...for any look direction");
    }

    @Test
    void theArcTurnsWithTheLookDirection() {
        double[] west = {-1, 0, 0};                         // facing -X
        assertTrue(hits(west, mob(-2.5, 0, 0)));
        assertFalse(hits(west, mob(0, 0, 2.5)), "the old forward is now 90 degrees off");
    }

    @Test
    void lookingStraightUpOrDownHasNoYawAndStillHitsWhatIsAboveOrBelow() {
        double[] up = {0, 1, 0};
        double[][] overhead = {{-0.3, 3.0, -0.3}, {0.3, 4.5, 0.3}};   // 1.4 above the eye
        assertTrue(hits(up, overhead), "a vertical look has no horizontal heading to compare");
        double[] down = {0, -1, 0};
        double[][] underfoot = {{-0.3, -1.0, -0.3}, {0.3, 0.2, 0.3}};
        assertTrue(hits(down, underfoot));
    }

    @Test
    void nonFiniteOrDegenerateInputMatchesNothing() {
        double[][] b = mob(0, 0, 2.5);
        assertFalse(FireBladeArc.inArc(EYE, new double[] {0, 0, 0}, b[0], b[1], R, YAW, PITCH), "zero look");
        assertFalse(FireBladeArc.inArc(EYE, new double[] {Double.NaN, 0, 1}, b[0], b[1], R, YAW, PITCH));
        assertFalse(FireBladeArc.inArc(new double[] {Double.POSITIVE_INFINITY, 0, 0}, FORWARD, b[0], b[1], R, YAW, PITCH));
        assertFalse(FireBladeArc.inArc(EYE, FORWARD, b[0], b[1], Double.NaN, YAW, PITCH));
    }

    // ---- the crescent the VFX draws ----

    @Test
    void theCrescentSweepsFromLowRightToHighLeft() {
        double[][] pts = FireBladeArc.crescentLocal(FireBladeArc.CRESCENT_REACH, 9);
        assertEquals(9, pts.length);
        double[] first = pts[0];
        double[] last = pts[pts.length - 1];
        assertTrue(first[0] > 0 && last[0] < 0, "right to left (local x is the caster's right)");
        assertTrue(first[1] < 0 && last[1] > 0, "low to high (FA-2: sweeping from low to high)");
        for (int i = 1; i < pts.length; i++) {
            assertTrue(pts[i][0] < pts[i - 1][0], "moves steadily leftwards at point " + i);
            assertTrue(pts[i][1] > pts[i - 1][1], "rises steadily at point " + i);
        }
    }

    @Test
    void theCrescentBulgesAwayFromTheCaster() {
        double[][] pts = FireBladeArc.crescentLocal(FireBladeArc.CRESCENT_REACH, 9);
        double mid = pts[4][2];
        assertTrue(mid > pts[0][2] && mid > pts[8][2], "the middle is the farthest forward: a crescent, not a chord");
    }

    @Test
    void everyPointOfTheCrescentLiesInsideTheDamageArc() {
        // What you see is what hurts: a mob standing on the drawn slash must be hit.
        for (double[] p : FireBladeArc.crescentLocal(FireBladeArc.CRESCENT_REACH, 9)) {
            double[] world = {EYE[0] - p[0], EYE[1] + p[1], EYE[2] + p[2]}; // facing +Z: local right is world -X
            assertTrue(FireBladeArc.inArc(EYE, FORWARD, world, world, R, YAW, PITCH),
                    "crescent point " + java.util.Arrays.toString(p) + " is outside the damage arc");
            assertTrue(Math.sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]) <= R,
                    "crescent point beyond the damage range");
        }
    }

    @Test
    void theFrameIsOrthonormalAndPutsRightOnTheCastersRight() {
        double[][] f = FireBladeArc.frame(new double[] {0, 0, 1});           // facing +Z
        assertArrayEquals(new double[] {-1, 0, 0}, f[0], 1e-9, "right of +Z is -X");
        assertArrayEquals(new double[] {0, 1, 0}, f[1], 1e-9, "up");
        double n = Math.sqrt(0.09 + 0.25 + 0.64);
        double[] look = {0.3 / n, -0.5 / n, 0.8 / n};
        double[][] g = FireBladeArc.frame(look);
        assertEquals(0.0, dot(g[0], look), 1e-9, "right is perpendicular to the look");
        assertEquals(0.0, dot(g[1], look), 1e-9, "up is perpendicular to the look");
        assertEquals(0.0, dot(g[0], g[1]), 1e-9);
        assertEquals(1.0, dot(g[0], g[0]), 1e-9);
        assertEquals(1.0, dot(g[1], g[1]), 1e-9);
        assertTrue(g[1][1] > 0, "up stays up when looking slightly down");
    }

    @Test
    void theFrameSurvivesAVerticalLook() {
        for (double y : new double[] {1, -1}) {
            double[][] f = FireBladeArc.frame(new double[] {0, y, 0});
            for (double[] v : f) for (double c : v) assertTrue(Double.isFinite(c));
            assertEquals(1.0, dot(f[0], f[0]), 1e-9);
            assertEquals(1.0, dot(f[1], f[1]), 1e-9);
            assertEquals(0.0, dot(f[0], f[1]), 1e-9);
        }
    }

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
}
