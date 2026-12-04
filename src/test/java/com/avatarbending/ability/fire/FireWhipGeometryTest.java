package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Whip's geometry: shoulder, fan, the drawn curve and the hit test against that curve. */
class FireWhipGeometryTest {

    private static final double[] EYE = {10.5, 65.62, -3.5};
    private static final double[] SOUTH = {0, 0, 1};

    private static double len(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    // ---- shoulder -------------------------------------------------------------------------------

    @Test
    void theShoulderIsToTheRightAndBelowTheEye() {
        double[] s = FireWhipGeometry.shoulder(EYE, SOUTH);
        // Facing +Z (south) the caster's right is -X.
        assertEquals(EYE[0] - FireWhipCurve.SHOULDER_RIGHT, s[0], 1e-12);
        assertEquals(EYE[1] - FireWhipCurve.SHOULDER_DOWN, s[1], 1e-12);
        assertEquals(EYE[2], s[2], 1e-12);
        double[] east = FireWhipGeometry.shoulder(EYE, new double[] {1, 0, 0});
        assertEquals(EYE[2] + FireWhipCurve.SHOULDER_RIGHT, east[2], 1e-12, "facing +X the right is +Z");
        assertEquals(EYE[0], east[0], 1e-12);
    }

    @Test
    void theShoulderIgnoresPitchAndSurvivesAVerticalLook() {
        double[] flat = FireWhipGeometry.shoulder(EYE, SOUTH);
        double[] pitched = FireWhipGeometry.shoulder(EYE, new double[] {0, -0.7, 0.7});
        assertArrayEquals(flat, pitched, 1e-12, "right is horizontal, whatever the pitch");
        double[] up = FireWhipGeometry.shoulder(EYE, new double[] {0, 1, 0});
        assertEquals(EYE[0] - FireWhipCurve.SHOULDER_RIGHT, up[0], 1e-12, "a vertical look falls back to a right of -X");
        assertTrue(Double.isFinite(up[0]) && Double.isFinite(up[1]) && Double.isFinite(up[2]));
    }

    // ---- fan -------------------------------------------------------------------------------------

    @Test
    void theFanIsSymmetricWithTheMiddleLashOnTheLook() {
        double[][] fan = FireWhipGeometry.fan(SOUTH, 5, 18.0);
        assertEquals(5, fan.length);
        assertArrayEquals(SOUTH, fan[2], 1e-12, "the middle of an odd fan is the look itself");
        for (int i = 0; i < 2; i++) {
            double[] a = fan[i], b = fan[4 - i];
            assertEquals(a[0], -b[0], 1e-12, "mirror images about the look");
            assertEquals(a[2], b[2], 1e-12);
        }
        for (double[] d : fan) assertEquals(1.0, len(d), 1e-12, "unit directions");
    }

    @Test
    void theFanLashesAreEighteenDegreesApart() {
        double[][] fan = FireWhipGeometry.fan(SOUTH, 5, 18.0);
        for (int i = 0; i + 1 < fan.length; i++) {
            double dot = fan[i][0] * fan[i + 1][0] + fan[i][1] * fan[i + 1][1] + fan[i][2] * fan[i + 1][2];
            assertEquals(18.0, Math.toDegrees(Math.acos(dot)), 1e-9);
        }
        // The outermost lash is 36 degrees off the look.
        double dot = fan[0][2];
        assertEquals(36.0, Math.toDegrees(Math.acos(dot)), 1e-9);
    }

    @Test
    void theFanKeepsThePitchOfTheLook() {
        double[] pitched = {0, -0.5, Math.sqrt(0.75)};
        for (double[] d : FireWhipGeometry.fan(pitched, 5, 18.0)) {
            assertEquals(-0.5, d[1], 1e-12, "rotating about the vertical axis cannot change the pitch");
        }
    }

    @Test
    void anOddFanIsRightToLeftAndAnEvenFanHasNoMiddle() {
        double[][] fan = FireWhipGeometry.fan(SOUTH, 5, 18.0);
        assertTrue(fan[0][0] < 0 && fan[4][0] > 0, "index 0 is the caster's right (-X facing +Z)");
        double[][] two = FireWhipGeometry.fan(SOUTH, 2, 20.0);
        assertEquals(-Math.sin(Math.toRadians(10)), two[0][0], 1e-12);
        assertEquals(Math.sin(Math.toRadians(10)), two[1][0], 1e-12);
    }

    @Test
    void aDegenerateFanIsEmpty() {
        assertEquals(0, FireWhipGeometry.fan(SOUTH, 0, 18.0).length);
        assertEquals(0, FireWhipGeometry.fan(new double[] {0, 0, 0}, 5, 18.0).length);
        assertEquals(0, FireWhipGeometry.fan(new double[] {Double.NaN, 0, 1}, 5, 18.0).length);
        assertEquals(0, FireWhipGeometry.fan(SOUTH, 5, Double.POSITIVE_INFINITY).length);
    }

    // ---- arc -------------------------------------------------------------------------------------

    @Test
    void theArcStartsAndEndsExactlyAndHasTheRequestedPointCount() {
        double[] from = {0, 1, 0}, to = {0, 1, 6};
        double[][] arc = FireWhipGeometry.arc(from, to, 1, 0.12, FireWhipCurve.ARC_POINTS);
        assertEquals(FireWhipCurve.ARC_POINTS, arc.length);
        assertArrayEquals(from, arc[0], 0.0);
        assertArrayEquals(to, arc[arc.length - 1], 0.0);
        assertThrows(IllegalArgumentException.class, () -> FireWhipGeometry.arc(from, to, 1, 0.12, 1));
    }

    @Test
    void theArcBulgesSidewaysByTheLiftFractionAtItsMidpoint() {
        double[] from = {0, 1, 0}, to = {0, 1, 6};
        double[][] left = FireWhipGeometry.arc(from, to, 1, 0.12, 9);
        double[][] right = FireWhipGeometry.arc(from, to, -1, 0.12, 9);
        double[] mid = left[4];
        assertEquals(3.0, mid[2], 1e-9, "the midpoint is half way along");
        assertEquals(0.12 * 6.0, mid[0], 1e-9, "bulges 12% of the length, to +X (the left when facing +Z)");
        assertEquals(1.0, mid[1], 1e-12, "the bulge is horizontal");
        assertEquals(-mid[0], right[4][0], 1e-9, "the other side bulges the other way");
        double[][] straight = FireWhipGeometry.arc(from, to, 0, 0.12, 9);
        assertEquals(0.0, straight[4][0], 1e-12, "no side, no bulge");
    }

    @Test
    void aVerticalOrZeroLengthChordStillGivesFinitePoints() {
        for (double[][] arc : new double[][][] {
                FireWhipGeometry.arc(new double[] {0, 0, 0}, new double[] {0, 5, 0}, 1, 0.12, 9),
                FireWhipGeometry.arc(new double[] {1, 2, 3}, new double[] {1, 2, 3}, 1, 0.12, 9)}) {
            for (double[] p : arc) {
                for (double c : p) assertTrue(Double.isFinite(c));
            }
        }
    }

    @Test
    void theTipOfAPartlyUnfurledLashIsOnTheChord() {
        double[] tip = FireWhipGeometry.lerp(new double[] {0, 0, 0}, new double[] {0, 3, 6}, 1.0 / 3.0);
        assertArrayEquals(new double[] {0, 1, 2}, tip, 1e-12);
    }

    // ---- the hit test ------------------------------------------------------------------------------

    private static double[][] straightLash() {
        // 6 blocks along +Z at x=0, y=1, no bulge, so the expected distances are exact.
        return FireWhipGeometry.arc(new double[] {0, 1, 0}, new double[] {0, 1, 6}, 0, 0, 7);
    }

    @Test
    void aBoxOnTheLashIsTouchedAndOneFarOffItIsNot() {
        double[][] lash = straightLash();
        assertTrue(FireWhipGeometry.arcTouchesBox(lash, new double[] {-0.3, 0, 2.7}, new double[] {0.3, 1.95, 3.3}, 0.6));
        assertFalse(FireWhipGeometry.arcTouchesBox(lash, new double[] {4.0, 0, 2.7}, new double[] {4.6, 1.95, 3.3}, 0.6));
        assertFalse(FireWhipGeometry.arcTouchesBox(lash, new double[] {-0.3, 0, 7.5}, new double[] {0.3, 1.95, 8.1}, 0.6),
                "beyond the tip");
        assertFalse(FireWhipGeometry.arcTouchesBox(lash, new double[] {-0.3, 0, -3.3}, new double[] {0.3, 1.95, -2.7}, 0.6),
                "behind the caster");
    }

    @Test
    void theHitRadiusInflatesTheBoxOnEverySide() {
        double[][] lash = straightLash();
        // A 0.6-wide box whose near face is 0.5 off the lash: touched at radius 0.6, missed at 0.4.
        double[] min = {0.5, 0, 2.7}, max = {1.1, 1.95, 3.3};
        assertTrue(FireWhipGeometry.arcTouchesBox(lash, min, max, 0.6));
        assertFalse(FireWhipGeometry.arcTouchesBox(lash, min, max, 0.4));
    }

    @Test
    void aDiagonalLashDoesNotHitWhatThePlansFatBoxWouldHaveHit() {
        // The plan hurt everything inside AABB(base, tip) inflated by 0.6. For this diagonal lash from
        // (0,1,0) to (6,1,6) that box covers the whole 6 x 6 square, including a creature standing
        // at (5.5, y, 0.5), 4.9 blocks from the lash. The curve sweep must NOT hit it.
        double[][] lash = FireWhipGeometry.arc(new double[] {0, 1, 0}, new double[] {6, 1, 6}, 0, 0, 7);
        double[] min = {5.2, 0, 0.2}, max = {5.8, 1.95, 0.8};
        assertFalse(FireWhipGeometry.arcTouchesBox(lash, min, max, 0.6));
        // ...and a creature right on the diagonal is hit.
        assertTrue(FireWhipGeometry.arcTouchesBox(lash, new double[] {2.7, 0, 2.7}, new double[] {3.3, 1.95, 3.3}, 0.6));
    }

    @Test
    void aThinTargetBetweenTwoControlPointsIsNotSkipped() {
        // Two-point lash 12 blocks long: a very thin box in the middle must still be found (a swept
        // test, not a sampled one).
        double[][] lash = {{0, 1, 0}, {0, 1, 12}};
        assertTrue(FireWhipGeometry.arcTouchesBox(lash, new double[] {-0.01, 0, 5.99}, new double[] {0.01, 2, 6.01}, 0.0));
    }

    @Test
    void theCurveIsWhatIsTestedNotTheChord() {
        // A strongly bulged lash passes through x ~ 0.72 at its middle (lift 12% of 6 blocks). A
        // creature there is hit by the curve; the straight chord (x = 0) with a 0.3 radius would miss.
        double[][] bulged = FireWhipGeometry.arc(new double[] {0, 1, 0}, new double[] {0, 1, 6}, 1, 0.12, 9);
        double[] min = {0.6, 0, 2.9}, max = {0.9, 1.95, 3.1};
        assertTrue(FireWhipGeometry.arcTouchesBox(bulged, min, max, 0.0), "the drawn curve passes through the box");
        assertFalse(FireWhipGeometry.arcTouchesBox(straightLash(), min, max, 0.0), "the straight chord does not");
    }

    @Test
    void degenerateInputTouchesNothing() {
        double[] min = {-1, 0, -1}, max = {1, 2, 1};
        assertFalse(FireWhipGeometry.arcTouchesBox(null, min, max, 0.6));
        assertFalse(FireWhipGeometry.arcTouchesBox(new double[][] {{0, 1, 0}}, min, max, 0.6), "one point is no lash");
        assertFalse(FireWhipGeometry.arcTouchesBox(straightLash(), min, max, Double.NaN));
        assertFalse(FireWhipGeometry.arcTouchesBox(straightLash(), min, max, -1));
        assertFalse(FireWhipGeometry.arcTouchesBox(new double[][] {{0, 1, Double.NaN}, {0, 1, 5}}, min, max, 0.6));
    }

    @Test
    void theDistanceToFirstTouchOrdersCreaturesAlongTheLash() {
        double[][] lash = straightLash();
        double near = FireWhipGeometry.distanceToFirstTouch(lash,
                new double[] {-0.3, 0, 1.7}, new double[] {0.3, 1.95, 2.3}, 0.0);
        double far = FireWhipGeometry.distanceToFirstTouch(lash,
                new double[] {-0.3, 0, 4.7}, new double[] {0.3, 1.95, 5.3}, 0.0);
        assertEquals(1.7, near, 1e-9);
        assertEquals(4.7, far, 1e-9);
        assertTrue(near < far);
        assertTrue(Double.isInfinite(FireWhipGeometry.distanceToFirstTouch(lash,
                new double[] {3, 0, 1}, new double[] {4, 2, 2}, 0.0)), "a miss is infinitely far");
        assertEquals(0.0, FireWhipGeometry.distanceToFirstTouch(lash,
                new double[] {-1, 0, -1}, new double[] {1, 2, 1}, 0.0), 1e-9, "a creature on the shoulder is touched at 0");
    }

    // ---- the drawn swing ------------------------------------------------------------------------

    @Test
    void theDrawnLashKeepsItsEndpointsAndBowsWellOutOfTheStraightLine() {
        double[] from = {0, 65, 0}, to = {0, 65, 6};
        double[][] hit = FireWhipGeometry.arc(from, to, 1, FireWhipCurve.LIFT_FRACTION, FireWhipCurve.ARC_POINTS);
        double[][] drawn = FireWhipGeometry.swingArc(hit);
        assertEquals(hit.length, drawn.length);
        assertArrayEquals(from, drawn[0], 1e-12);
        assertArrayEquals(to, drawn[drawn.length - 1], 1e-12);
        double maxOff = 0;
        for (double[] p : drawn) maxOff = Math.max(maxOff, Math.hypot(p[0], p[1] - 65));
        assertTrue(maxOff > 0.3 * 6, "a big arc, not a straight beam: " + maxOff);
        assertEquals(0, hit[1][1] - 65, 1e-12, "the hit-tested curve itself is untouched");
    }

    @Test
    void aDegenerateLashIsReturnedUnchanged() {
        double[][] p = {{1, 2, 3}, {1, 2, 3}, {1, 2, 3}};
        assertArrayEquals(p[1], FireWhipGeometry.swingArc(p)[1], 1e-12);
    }

    // ---- barrage: two hands, lashes bow round the outside of the throwing hand -----------------------

    @Test
    void barrageLashesAlternateHandsAndBowOutsideTheirOwnHand() {
        double[] left = FireWhipGeometry.shoulder(EYE, SOUTH, -1);
        double[] right = FireWhipGeometry.shoulder(EYE, SOUTH, 1);
        assertTrue(left[0] > EYE[0] && right[0] < EYE[0], "facing +Z the right hand is at -X, the left at +X");
        double[] tip = {EYE[0], EYE[1], EYE[2] + 8};
        for (int k = 0; k < 4; k++) {
            double[] root = k % 2 == 0 ? right : left;
            double[][] arc = FireWhipGeometry.arc(root, tip, FireWhipGeometry.barrageSide(k), 0.05, 9);
            double[][] drawn = FireWhipGeometry.swingArc(arc, 1.0, true);
            double belly = drawn[drawn.length / 2][0] - (root[0] + tip[0]) / 2;
            if (k % 2 == 0) assertTrue(belly < -0.5, "the right hand's lash bows to the right (-X), was " + belly);
            else assertTrue(belly > 0.5, "the left hand's lash bows to the left (+X), was " + belly);
        }
    }

    @Test
    void aSweepingLashBendsSidewaysMoreThanItRises() {
        double[] from = {0, 65, 0}, to = {0, 65, 8};
        double[][] arc = FireWhipGeometry.arc(from, to, -1, 0.05, 9);
        double[][] sweep = FireWhipGeometry.swingArc(arc, 1.0, true);
        double[][] plain = FireWhipGeometry.swingArc(arc, 1.0);
        int m = arc.length / 2;
        assertTrue(Math.abs(sweep[m][0]) > 2 * (sweep[m][1] - 65), "the sweep is mostly lateral");
        assertTrue(Math.abs(sweep[m][0]) > Math.abs(plain[m][0]), "wider sideways than the plain lash");
        assertTrue(sweep[m][1] < plain[m][1], "and lower than the plain lash");
        assertArrayEquals(from, sweep[0], 1e-12);
        assertArrayEquals(to, sweep[sweep.length - 1], 1e-12);
    }
}
