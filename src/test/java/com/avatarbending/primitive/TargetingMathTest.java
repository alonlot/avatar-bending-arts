package com.avatarbending.primitive;

import com.avatarbending.primitive.TargetingMath.Vec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TargetingMathTest {
    private static final Vec ORIGIN = new Vec(0, 0, 0);
    private static final Vec PLUS_Z = new Vec(0, 0, 1);
    private static final double EPS = 1e-9;

    // ---- cone --------------------------------------------------------------------------

    @Test
    void pointOnTheAxisWithinRangeIsInTheCone() {
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, 5), 10, 15));
    }

    @Test
    void axisLengthDoesNotMatterOnlyItsDirection() {
        assertTrue(TargetingMath.inCone(ORIGIN, new Vec(0, 0, 40), new Vec(0, 0, 5), 10, 15));
    }

    @Test
    void pointBeyondRangeIsNotInTheCone() {
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, 10.01), 10, 15));
    }

    @Test
    void pointExactlyAtRangeIsInTheCone() {
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, 10), 10, 15));
    }

    @Test
    void pointExactlyOnTheHalfAngleBoundaryIsIncluded() {
        // 45 degrees off +Z in the XZ plane.
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(3, 0, 3), 10, 45));
    }

    @Test
    void pointExactlyOnTheBoundaryIsIncludedDespiteCosineRounding() {
        // atan(3 / sqrt(3)) is exactly 60 degrees, but cos(toRadians(60)) rounds to
        // 0.5000000000000001, so without the boundary tolerance this exact-boundary point
        // would be excluded.
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(3, 0, Math.sqrt(3)), 10, 60));
    }

    @Test
    void pointJustOutsideTheHalfAngleIsExcluded() {
        // atan(3.1 / 3) is about 45.95 degrees.
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(3.1, 0, 3), 10, 45));
    }

    @Test
    void pointJustInsideTheHalfAngleIsIncluded() {
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(2.9, 0, 3), 10, 45));
    }

    @Test
    void pointBehindTheApexIsNotInTheCone() {
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, -3), 10, 60));
    }

    @Test
    void pointBehindTheApexIsNotInAWideCone() {
        // 89 degrees still excludes anything behind the apex plane.
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(1, 0, -0.5), 10, 89));
    }

    @Test
    void zeroLengthAxisMatchesNothing() {
        assertFalse(TargetingMath.inCone(ORIGIN, ORIGIN, new Vec(0, 0, 1), 10, 90));
    }

    @Test
    void nonFiniteInputsMatchNothing() {
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, Double.NaN), 10, 45));
        assertFalse(TargetingMath.inCone(ORIGIN, new Vec(Double.NaN, 0, 1), new Vec(0, 0, 1), 10, 45));
    }

    @Test
    void pointAtTheApexIsInTheCone() {
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, ORIGIN, 10, 10));
    }

    @Test
    void conePointsAlongAnArbitraryAxis() {
        Vec axis = new Vec(1, 0, 0);
        assertTrue(TargetingMath.inCone(new Vec(5, 5, 5), axis, new Vec(8, 5.5, 5), 10, 20));
        assertFalse(TargetingMath.inCone(new Vec(5, 5, 5), axis, new Vec(5, 5, 8), 10, 20));
    }

    @Test
    void zeroHalfAngleMatchesOnlyTheAxis() {
        assertTrue(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, 4), 10, 0));
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0.01, 0, 4), 10, 0));
    }

    @Test
    void negativeRangeMatchesNothingOffTheApex() {
        assertFalse(TargetingMath.inCone(ORIGIN, PLUS_Z, new Vec(0, 0, 1), -1, 45));
    }

    // ---- sphere (distance to a bounding box) -------------------------------------------

    @Test
    void distanceToBoxIsZeroInside() {
        assertEquals(0.0, TargetingMath.distanceSqToBox(new Vec(0.5, 0.5, 0.5), 0, 0, 0, 1, 1, 1), EPS);
    }

    @Test
    void distanceToBoxMeasuresToTheNearestFace() {
        assertEquals(4.0, TargetingMath.distanceSqToBox(new Vec(3, 0.5, 0.5), 0, 0, 0, 1, 1, 1), EPS);
    }

    @Test
    void distanceToBoxMeasuresToTheNearestCorner() {
        assertEquals(3.0, TargetingMath.distanceSqToBox(new Vec(-1, -1, -1), 0, 0, 0, 1, 1, 1), EPS);
    }

    @Test
    void boxInSphereCountsABoxWhoseEdgeIsWithinRadiusEvenIfItsCentreIsNot() {
        // A 4-wide box whose centre is 4.5 away but whose near face is 2.5 away.
        assertTrue(TargetingMath.boxInSphere(ORIGIN, 3, 2.5, 0, -2, 6.5, 2, 2));
        assertFalse(TargetingMath.boxInSphere(ORIGIN, 2, 2.5, 0, -2, 6.5, 2, 2));
    }

    @Test
    void boxInSphereBoundaryIsInclusive() {
        assertTrue(TargetingMath.boxInSphere(ORIGIN, 2, 2, 0, 0, 3, 1, 1));
    }

    @Test
    void boxInSphereRejectsNegativeOrNonFiniteRadius() {
        assertFalse(TargetingMath.boxInSphere(ORIGIN, -1, -1, -1, -1, 1, 1, 1));
        assertFalse(TargetingMath.boxInSphere(ORIGIN, Double.NaN, -1, -1, -1, 1, 1, 1));
    }

    // ---- tether ------------------------------------------------------------------------

    @Test
    void tetherInsideSlackDoesNotPull() {
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 1.0), 1.5, 10, 0.8));
    }

    @Test
    void tetherExactlyAtSlackDoesNotPull() {
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 1.5), 1.5, 10, 0.8));
    }

    @Test
    void tetherBeyondMaxLengthSnapsAndDoesNotPull() {
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 10.5), 1.5, 10, 0.8));
    }

    @Test
    void tetherPullsTowardTheAnchor() {
        Vec pull = TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 6), 1.5, 10, 0.8);
        assertTrue(pull.z() < 0, "must pull the target back toward the anchor, got " + pull);
        assertEquals(0.0, pull.x(), EPS);
        assertEquals(0.0, pull.y(), EPS);
    }

    @Test
    void tetherPullRampsFromZeroAtSlackToFullStrengthAtMaxLength() {
        Vec atMax = TargetingMath.tetherPull(ORIGIN, new Vec(10, 0, 0), 2, 10, 0.8);
        assertEquals(-0.8, atMax.x(), EPS);
        Vec halfway = TargetingMath.tetherPull(ORIGIN, new Vec(6, 0, 0), 2, 10, 0.8);
        assertEquals(-0.4, halfway.x(), EPS);
    }

    @Test
    void tetherPullIsAlongTheLineBetweenThem() {
        Vec pull = TargetingMath.tetherPull(new Vec(1, 1, 1), new Vec(4, 5, 1), 0, 5, 1.0);
        // direction (-3,-4,0)/5 at full strength (distance 5 == maxLength)
        assertEquals(-0.6, pull.x(), EPS);
        assertEquals(-0.8, pull.y(), EPS);
        assertEquals(0.0, pull.z(), EPS);
    }

    @Test
    void tetherWithMaxLengthNotBeyondSlackNeverPulls() {
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 3), 3, 3, 1));
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 3), 4, 3, 1));
    }

    @Test
    void tetherRejectsNonFiniteInput() {
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, Double.NaN), 1, 10, 1));
        assertEquals(Vec.ZERO, TargetingMath.tetherPull(ORIGIN, new Vec(0, 0, 5), 1, 10, Double.POSITIVE_INFINITY));
    }
}
