package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The breath's cone as a chain of spheres tested against a creature's box. */
class FireBreathGeometryTest {

    private static final double[] APEX = {0, 0, 0};
    private static final double[] PLUS_Z = {0, 0, 1};
    private static final double LENGTH = 5.0, R0 = 0.3, R1 = 1.0;

    /** A creature-sized box (0.6 x 1.8) standing with its centre at (x, y, z). */
    private static boolean touches(double[] dir, double reach, double x, double y, double z) {
        return FireBreathGeometry.touchesCone(APEX, dir, reach, LENGTH, R0, R1,
                x - 0.3, y - 0.9, z - 0.3, x + 0.3, y + 0.9, z + 0.3);
    }

    @Test
    void aCreatureOnTheAxisInsideTheReachIsHit() {
        assertTrue(touches(PLUS_Z, 5.0, 0, 0, 3.0));
        assertTrue(touches(PLUS_Z, 5.0, 0, 0, 0.8), "right in front of the mouth");
        assertTrue(touches(PLUS_Z, 5.0, 0, 0, 4.8), "at the very end of the flame");
    }

    @Test
    void aCreatureBeyondTheReachIsNot() {
        assertFalse(touches(PLUS_Z, 5.0, 0, 0, 6.0));
        assertFalse(touches(PLUS_Z, 2.0, 0, 0, 4.0), "the flame front has not got that far yet");
        assertTrue(touches(PLUS_Z, 4.0, 0, 0, 4.0), "...and has once the reach covers it");
    }

    @Test
    void aCreatureBehindTheMouthIsNotHit() {
        assertFalse(touches(PLUS_Z, 5.0, 0, 0, -1.5));
        assertFalse(touches(PLUS_Z, 5.0, 1.0, 0, -1.0));
    }

    @Test
    void theConeIsNarrowAtTheMouthAndWideAtTheEnd() {
        // 1 block to the side, near the mouth: outside the 0.3 radius; the same offset at 4.5 blocks: inside the ~0.95 radius.
        assertFalse(touches(PLUS_Z, 5.0, 1.3, 0, 0.8), "a creature beside the mouth is not in the flame");
        assertTrue(touches(PLUS_Z, 5.0, 1.0, 0, 4.5), "the same offset far along the cone is");
    }

    @Test
    void aChargedConeIsWiderThanAPlainOne() {
        double wideEnd = 2.5;
        boolean plain = FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, LENGTH, R0, 1.0, 1.9, -0.9, 3.7, 2.5, 0.9, 4.3);
        boolean charged = FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, LENGTH, R0, wideEnd, 1.9, -0.9, 3.7, 2.5, 0.9, 4.3);
        assertFalse(plain, "a creature 2.2 blocks off the axis is outside an uncharged cone");
        assertTrue(charged, "...and inside a fully charged one");
    }

    @Test
    void theConeFollowsAnyAxisNotJustPlusZ() {
        double[] diagonal = {1, 0, 1};
        double d = 3.0 / Math.sqrt(2.0);
        assertTrue(touches(diagonal, 5.0, d, 0, d), "3 blocks along a diagonal axis");
        assertFalse(touches(diagonal, 5.0, d, 0, -d), "the mirror image across the axis is not");
        double[] up = {0, 1, 0};
        assertTrue(FireBreathGeometry.touchesCone(APEX, up, 5.0, LENGTH, R0, R1, -0.3, 2.5, -0.3, 0.3, 4.3, 0.3), "straight up");
        assertFalse(FireBreathGeometry.touchesCone(APEX, up, 5.0, LENGTH, R0, R1, -0.3, 2.5, 3.0, 0.3, 4.3, 3.6), "off to the side of an upward cone");
    }

    @Test
    void anAxisThatIsNotNormalisedBehavesLikeItsDirection() {
        double[] scaled = {0, 0, 7.5};
        assertEquals(touches(PLUS_Z, 5.0, 0.4, 0, 2.0), touches(scaled, 5.0, 0.4, 0, 2.0));
        assertEquals(touches(PLUS_Z, 5.0, 2.0, 0, 2.0), touches(scaled, 5.0, 2.0, 0, 2.0));
    }

    @Test
    void degenerateInputMatchesNothing() {
        assertFalse(touches(new double[] {0, 0, 0}, 5.0, 0, 0, 1), "no direction, no flame");
        assertFalse(touches(PLUS_Z, 0.0, 0, 0, 0.1), "no reach, no flame");
        assertFalse(touches(PLUS_Z, -2.0, 0, 0, 1));
        assertFalse(touches(PLUS_Z, Double.NaN, 0, 0, 1));
        assertFalse(touches(new double[] {Double.NaN, 0, 1}, 5.0, 0, 0, 1));
        assertFalse(FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, 0.0, R0, R1, -1, -1, 1, 1, 1, 3), "no length");
        assertFalse(FireBreathGeometry.touchesCone(new double[] {Double.POSITIVE_INFINITY, 0, 0}, PLUS_Z, 5.0, LENGTH, R0, R1, -1, -1, 1, 1, 1, 3));
    }

    @Test
    void theConeIsFlatEndedSoAFatConeDoesNotHitACreatureBeyondItsEnd() {
        // A fully charged cone ends 2.5 blocks wide: its last sphere's rounded edge would reach 2.5 blocks past the end.
        double wideEnd = 2.5;
        assertTrue(FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, LENGTH, R0, wideEnd, -0.3, -0.9, 4.5, 0.3, 0.9, 5.1),
                "straddling the end plane: hit");
        assertFalse(FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, LENGTH, R0, wideEnd, -0.3, -0.9, 5.2, 0.3, 0.9, 5.8),
                "wholly past the end plane: not hit, however wide the cone");
        assertFalse(FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, LENGTH, R0, wideEnd, -0.3, -0.9, -2.0, 0.3, 0.9, -0.1),
                "wholly behind the mouth: not hit");
    }

    @Test
    void theChainHasNoGapsASlenderCreatureCannotSlipThrough() {
        // A 0.1 wide post standing right on the axis at every distance in the first block must be hit.
        for (double z = 0.2; z < 5.0; z += 0.05) {
            assertTrue(FireBreathGeometry.touchesCone(APEX, PLUS_Z, 5.0, LENGTH, R0, R1,
                    -0.05, -0.9, z - 0.05, 0.05, 0.9, z + 0.05), "slipped through at z=" + z);
        }
    }

    @Test
    void radiusGrowsLinearlyAndClamps() {
        assertEquals(R0, FireBreathGeometry.radiusAt(0, LENGTH, R0, R1), 1e-12);
        assertEquals(R1, FireBreathGeometry.radiusAt(LENGTH, LENGTH, R0, R1), 1e-12);
        assertEquals((R0 + R1) / 2, FireBreathGeometry.radiusAt(LENGTH / 2, LENGTH, R0, R1), 1e-12);
        assertEquals(R0, FireBreathGeometry.radiusAt(-3, LENGTH, R0, R1), 1e-12, "before the apex clamps");
        assertEquals(R1, FireBreathGeometry.radiusAt(99, LENGTH, R0, R1), 1e-12, "past the end clamps");
        assertEquals(R0, FireBreathGeometry.radiusAt(1, 0.0, R0, R1), 1e-12, "no length: the start radius");
    }

    @Test
    void theEmitterHalfAngleMatchesTheConeThatIsHit() {
        double angle = FireBreathGeometry.halfAngleDegrees(LENGTH, R0, 2.5);
        assertEquals(Math.toDegrees(Math.atan2(2.2, 5.0)), angle, 1e-9);
        assertTrue(FireBreathGeometry.halfAngleDegrees(LENGTH, R0, 2.5) > FireBreathGeometry.halfAngleDegrees(LENGTH, R0, 1.0),
                "a wider cone opens at a wider angle");
        assertEquals(0.0, FireBreathGeometry.halfAngleDegrees(0.0, R0, R1), 0.0);
        assertEquals(0.0, FireBreathGeometry.halfAngleDegrees(LENGTH, 1.0, 0.5), 0.0, "never negative");
    }

    @Test
    void theMouthIsAheadOfAndBelowTheEye() {
        double[] mouth = FireBreathGeometry.mouth(new double[] {10, 5, 10}, new double[] {0, 0, 2});
        assertEquals(10.0, mouth[0], 1e-12);
        assertEquals(5.0 - FireBreathCurve.MOUTH_BELOW, mouth[1], 1e-12);
        assertEquals(10.0 + FireBreathCurve.MOUTH_AHEAD, mouth[2], 1e-12, "the look is normalised first");
        double[] still = FireBreathGeometry.mouth(new double[] {1, 2, 3}, new double[] {0, 0, 0});
        assertArrayEquals(new double[] {1, 2 - FireBreathCurve.MOUTH_BELOW, 3}, still, 1e-12, "a zero look leaves only the drop");
    }
}
