package com.avatarbending.ability.fire;

import com.avatarbending.ability.fire.FireballBarrageCurve.Shape;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The numbers, timing and aiming maths of Fireball Barrage and its scatter variant (Plan 1D task 7). */
class FireballBarrageCurveTest {

    private static final double EPS = 1e-9;
    private static final double[] SOUTH = {0, 0, 1};

    private static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    private static double len(double[] a) { return Math.sqrt(dot(a, a)); }
    private static double angleDeg(double[] a, double[] b) {
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot(a, b) / (len(a) * len(b))))));
    }

    // ---- shapes ----

    @Test
    void thePrimaryIsFiveSingleDartsAndTheScatterFifteenInThreeFiveRodClaws() {
        assertEquals(5, FireballBarrageCurve.totalDarts(FireballBarrageCurve.PRIMARY));
        assertEquals(1, FireballBarrageCurve.PRIMARY.dartsPerJab());
        assertEquals(15, FireballBarrageCurve.totalDarts(FireballBarrageCurve.SCATTER),
                "three throws of five rods");
        assertEquals(5, FireballBarrageCurve.SCATTER.dartsPerJab(), "Ozai's five-finger claw");
    }

    @Test
    void theClawKeepsTheOldDamagePerThrow() {
        // Three darts of 1.5 used to deal 4.5 a throw; five rods share about the same total.
        Shape s = FireballBarrageCurve.SCATTER;
        assertEquals(4.5, s.dartsPerJab() * s.damage(), 0.1);
    }

    @Test
    void theClawHandIsToTheRightBelowAndAheadOfTheEye() {
        // Facing +Z the caster's right is -X.
        double[] h = FireballBarrageCurve.handOrigin(new double[] {0, 10, 0}, new double[] {0, 0.3, 0.95});
        assertEquals(-FireballBarrageCurve.HAND_SIDE, h[0], 1e-9);
        assertEquals(10 + FireballBarrageCurve.HAND_DROP, h[1], 1e-9);
        assertEquals(FireballBarrageCurve.HAND_FORWARD, h[2], 1e-9);
        // A vertical look has no heading: the hand is straight below the eye, never NaN.
        double[] v = FireballBarrageCurve.handOrigin(new double[] {1, 2, 3}, new double[] {0, 1, 0});
        assertArrayEquals(new double[] {1, 2 + FireballBarrageCurve.HAND_DROP, 3}, v, 1e-9);
    }

    @Test
    void onlyTheScatterStartsFiresAndBurnsCreatures() {
        assertEquals(0, FireballBarrageCurve.PRIMARY.blockBudget(), "the primary's darts ignite no block");
        assertEquals(0, FireballBarrageCurve.PRIMARY.igniteSeconds(), "nor any creature");
        assertTrue(FireballBarrageCurve.SCATTER.blockBudget() > 0, "the scatter's darts start fires");
        assertTrue(FireballBarrageCurve.SCATTER.igniteSeconds() > 0);
    }

    @Test
    void aShapeAskingForTooManyDartsOrABadIntervalIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new Shape(9, 2, 3, 0, 0, 1, 10, 1f, 0.3f, 0, 0, 0, 0f)); // 18 > MAX_DARTS
        assertThrows(IllegalArgumentException.class, () ->
                new Shape(2, 1, 0, 0, 0, 1, 10, 1f, 0.3f, 0, 0, 0, 0f)); // interval 0
        assertThrows(IllegalArgumentException.class, () ->
                new Shape(0, 1, 3, 0, 0, 1, 10, 1f, 0.3f, 0, 0, 0, 0f)); // no jabs
    }

    // ---- timing ----

    @Test
    void jabsAreSpreadOverTicksFromTheCastTick() {
        Shape p = FireballBarrageCurve.PRIMARY;
        assertEquals(0, FireballBarrageCurve.jabTick(p, 0), "jab 0 leaves in the cast tick");
        assertEquals(3, FireballBarrageCurve.jabTick(p, 1));
        assertEquals(12, FireballBarrageCurve.lastJabTick(p));
        assertTrue(FireballBarrageCurve.volleyLifeTicks(p) > FireballBarrageCurve.lastJabTick(p),
                "the volley construct must outlive its last jab");
        assertEquals(8, FireballBarrageCurve.lastJabTick(FireballBarrageCurve.SCATTER));
    }

    @Test
    void dueJabsCountsTheJabsReachedAndCatchesUpAfterMissedTicks() {
        Shape p = FireballBarrageCurve.PRIMARY; // jabs at ticks 0, 3, 6, 9, 12
        assertEquals(0, FireballBarrageCurve.dueJabs(p, 1, 1));
        assertEquals(0, FireballBarrageCurve.dueJabs(p, 1, 2));
        assertEquals(1, FireballBarrageCurve.dueJabs(p, 1, 3));
        assertEquals(1, FireballBarrageCurve.dueJabs(p, 2, 6));
        assertEquals(2, FireballBarrageCurve.dueJabs(p, 1, 6), "two ticks missed: both jabs are thrown");
        assertEquals(4, FireballBarrageCurve.dueJabs(p, 1, 1000), "never more than the volley has");
        assertEquals(0, FireballBarrageCurve.dueJabs(p, 5, 1000), "nothing is due once every jab is thrown");
    }

    @Test
    void dartLifeCoversTheFlightPlusAFizzleTick() {
        Shape p = FireballBarrageCurve.PRIMARY;
        int flight = (int) Math.ceil(p.range() / p.speed());
        assertEquals(flight + 1, FireballBarrageCurve.dartLifeTicks(p), "flying steps plus one fizzle tick");
    }

    // ---- aiming ----

    @Test
    void aSingleDartWithNoJitterFliesExactlyAlongTheLook() {
        double[] d = FireballBarrageCurve.dartDirection(FireballBarrageCurve.PRIMARY, SOUTH, 0, 0, 0);
        assertArrayEquals(SOUTH, d, EPS);
    }

    @Test
    void theJitterIsBoundedByTheShapesAngle() {
        Shape p = FireballBarrageCurve.PRIMARY;
        for (double r1 : new double[] {-1, -0.4, 0, 0.7, 1}) {
            for (double r2 : new double[] {-1, 0.3, 1}) {
                double[] d = FireballBarrageCurve.dartDirection(p, SOUTH, 0, r1, r2);
                assertEquals(1.0, len(d), 1e-9, "a unit vector");
                // The two jitter axes are each <= jitter; their combined angle is below 1.5x that.
                assertTrue(angleDeg(d, SOUTH) <= p.jitterDegrees() * 1.5 + 1e-6,
                        "off by " + angleDeg(d, SOUTH) + " at " + r1 + "," + r2);
            }
        }
    }

    @Test
    void aWildRandomSampleIsClampedAndNanCountsAsZero() {
        Shape p = FireballBarrageCurve.PRIMARY;
        double[] wild = FireballBarrageCurve.dartDirection(p, SOUTH, 0, 1e9, -1e9);
        double[] edge = FireballBarrageCurve.dartDirection(p, SOUTH, 0, 1, -1);
        assertArrayEquals(edge, wild, EPS, "a sample outside [-1,1] is the nearest edge");
        assertArrayEquals(SOUTH, FireballBarrageCurve.dartDirection(p, SOUTH, 0, Double.NaN, Double.NaN), EPS);
    }

    @Test
    void theScatterFansEvenlyAcrossItsHalfAngleWithTheMiddleDartStraight() {
        Shape s = FireballBarrageCurve.SCATTER;
        assertEquals(-25.0, FireballBarrageCurve.fanYawDegrees(s, 0), EPS);
        assertEquals(-12.5, FireballBarrageCurve.fanYawDegrees(s, 1), EPS);
        assertEquals(0.0, FireballBarrageCurve.fanYawDegrees(s, 2), EPS);
        assertEquals(12.5, FireballBarrageCurve.fanYawDegrees(s, 3), EPS);
        assertEquals(25.0, FireballBarrageCurve.fanYawDegrees(s, 4), EPS);
        // A single-dart shape has no fan at all.
        assertEquals(0.0, FireballBarrageCurve.fanYawDegrees(FireballBarrageCurve.PRIMARY, 0), EPS);
    }

    @Test
    void theFanSpreadsToBothSidesOfTheCastersLook() {
        // Facing +Z (south) the caster's right hand is -X. Slot 2 (+yaw) must go right = -X.
        Shape noJitter = new Shape(3, 3, 4, 18.0, 0.0, 1.5, 14, 1f, 0.3f, 0, 0, 0, 0f);
        double[] left = FireballBarrageCurve.dartDirection(noJitter, SOUTH, 0, 0, 0);
        double[] middle = FireballBarrageCurve.dartDirection(noJitter, SOUTH, 1, 0, 0);
        double[] right = FireballBarrageCurve.dartDirection(noJitter, SOUTH, 2, 0, 0);
        assertTrue(left[0] > 0.2, "slot 0 swings to the caster's left (+X when facing +Z): " + left[0]);
        assertArrayEquals(SOUTH, middle, EPS);
        assertTrue(right[0] < -0.2, "slot 2 swings to the caster's right (-X when facing +Z): " + right[0]);
        assertEquals(18.0, angleDeg(left, SOUTH), 1e-6);
        assertEquals(18.0, angleDeg(right, SOUTH), 1e-6);
        assertEquals(left[0], -right[0], 1e-9, "symmetric about the look");
    }

    @Test
    void positivePitchAimsUpAndTheFanFollowsALookingUpCaster() {
        double[] up = FireballBarrageCurve.aim(SOUTH, 0, 10);
        assertTrue(up[1] > 0.1, "positive pitch is up: " + up[1]);
        // Looking steeply up the fan is still a unit vector and still spreads sideways.
        double[] steep = {0, 0.999, 0.0447};
        double[] fanned = FireballBarrageCurve.aim(steep, 18, 0);
        assertEquals(1.0, len(fanned), 1e-9);
        assertEquals(18.0, angleDeg(fanned, steep), 1e-6);
    }

    @Test
    void aVerticalOrDegenerateLookNeverProducesNanOrAZeroVector() {
        for (double[] look : new double[][] {{0, 1, 0}, {0, -1, 0}, {0, 0, 0}, {Double.NaN, 0, 1}}) {
            double[] d = FireballBarrageCurve.aim(look, 18, 5);
            assertEquals(1.0, len(d), 1e-9, "unit vector for look " + java.util.Arrays.toString(look));
            for (double c : d) assertFalse(Double.isNaN(c));
        }
    }

    @Test
    void theScatterFansDiagonallyAboutFiftyDegreesAndTheRollAlternatesPerJab() {
        Shape s = FireballBarrageCurve.SCATTER;
        assertEquals(50.0, 2 * s.fanHalfDegrees(), EPS, "the fan spans about 50 degrees");
        assertEquals(6, FireballBarrageCurve.strikeTicks(s), "0.3 s cock-back before the first jab");
        assertEquals(0, FireballBarrageCurve.strikeTicks(FireballBarrageCurve.PRIMARY), "the primary throws at once");
        Shape clean = new Shape(3, 3, 4, 25.0, 45.0, -3.0, 0.0, 1.5, 14, 1f, 0.3f, 0, 0, 0, 0f);
        double[] a = FireballBarrageCurve.dartDirection(clean, SOUTH, 0, 0, 0, 0);
        double[] c = FireballBarrageCurve.dartDirection(clean, SOUTH, 0, 2, 0, 0); // a 3-dart shape: slot 2 is the edge
        // The outer darts of one jab are 50 degrees apart, and part vertically (seen from the side) too.
        assertEquals(50.0, angleDeg(a, c), 2.0);
        assertTrue(Math.abs(a[1] - c[1]) > 0.5, "the fan parts in height: " + a[1] + " vs " + c[1]);
        assertTrue(Math.abs(a[0] - c[0]) > 0.3, "and sideways: " + a[0] + " vs " + c[0]);
        // The next jab is tilted the other way: the same slot is on the same side but at the mirrored height.
        double[] b = FireballBarrageCurve.dartDirection(clean, SOUTH, 1, 0, 0, 0);
        assertEquals(a[0], b[0], 0.05);
        assertTrue(a[1] < 0 && b[1] > 0, "the odd jab's fan leans the other way: " + a[1] + " vs " + b[1]);
    }

    @Test
    void theScatterFanSpreadsAroundTheAimLineNotOverIt() {
        Shape s = FireballBarrageCurve.SCATTER;
        for (int jab = 0; jab < s.jabs(); jab++) {
            for (int k = 0; k < s.dartsPerJab(); k++) {
                double[] d = FireballBarrageCurve.dartDirection(
                        new Shape(s.jabs(), s.dartsPerJab(), s.jabIntervalTicks(), s.fanHalfDegrees(), s.fanRollDegrees(),
                                s.fanPitchBiasDegrees(), 0.0, s.speed(), s.range(), s.damage(), s.hitRadius(),
                                s.igniteSeconds(), s.blockIgniteRadius(), s.blockBudget(), s.power()),
                        SOUTH, jab, k, 0, 0);
                double pitchUp = Math.toDegrees(Math.asin(d[1]));
                assertTrue(pitchUp <= 15.0 + 1e-6, "no dart rises more than 15 degrees: jab " + jab + " dart " + k + " " + pitchUp);
            }
        }
    }
}
