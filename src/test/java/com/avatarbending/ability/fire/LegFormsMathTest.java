package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The pure rules of Leg Forms: bounded caster movement, launch and push, ring placement. */
class LegFormsMathTest {

    private static final double EPS = 1e-9;

    private static double len(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    // ---- the caster's somersault hop ---------------------------------------------------------

    @Test
    void theHopIsUpAndDirectlyBehindTheCaster() {
        // yaw 0 faces +Z: behind is -Z.
        double[] h = LegFormsMath.somersaultHop(0.0);
        assertEquals(0.0, h[0], EPS);
        assertEquals(LegFormsMath.HOP_UP, h[1], EPS);
        assertEquals(-LegFormsMath.HOP_BACK, h[2], EPS);
        // yaw 90 faces -X: behind is +X.
        double[] east = LegFormsMath.somersaultHop(90.0);
        assertEquals(LegFormsMath.HOP_BACK, east[0], 1e-9);
        assertEquals(0.0, east[2], 1e-9);
        // yaw 180 faces -Z: behind is +Z. yaw -90 faces +X: behind is -X.
        assertEquals(LegFormsMath.HOP_BACK, LegFormsMath.somersaultHop(180.0)[2], 1e-9);
        assertEquals(-LegFormsMath.HOP_BACK, LegFormsMath.somersaultHop(-90.0)[0], 1e-9);
    }

    @Test
    void theHopHasTheSameSizeInEveryDirectionAndIsFiniteForGarbage() {
        for (double yaw = -720; yaw <= 720; yaw += 17) {
            double[] h = LegFormsMath.somersaultHop(yaw);
            assertEquals(LegFormsMath.HOP_BACK, Math.hypot(h[0], h[2]), 1e-9, "yaw " + yaw);
            assertEquals(LegFormsMath.HOP_UP, h[1], EPS);
        }
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY}) {
            double[] h = LegFormsMath.somersaultHop(bad);
            assertEquals(0.0, h[0], EPS);
            assertEquals(0.0, h[2], EPS);
            assertEquals(LegFormsMath.HOP_UP, h[1], EPS);
        }
    }

    // ---- the dropkick's lunge ----------------------------------------------------------------

    @Test
    void theLungeNeverGoesUpwardWhateverTheCasterLooksAt() {
        for (double pitch = -90; pitch <= 90; pitch += 3) {
            for (double yaw = -360; yaw <= 360; yaw += 23) {
                double[] v = LegFormsMath.lungeVelocity(yaw, pitch, LegFormsMath.LUNGE_SPEED);
                assertTrue(v[1] < 0.0, "lunge must dive: yaw " + yaw + " pitch " + pitch + " -> " + v[1]);
            }
        }
    }

    @Test
    void lookingLevelOrUpDivesAtTheMinimumAngle() {
        double[] level = LegFormsMath.lungeDirection(0.0, 0.0);
        double[] up = LegFormsMath.lungeDirection(0.0, -80.0);
        double expectedY = -Math.sin(Math.toRadians(LegFormsMath.MIN_DIVE_DEGREES));
        assertEquals(expectedY, level[1], 1e-9);
        assertEquals(expectedY, up[1], 1e-9, "looking up must not steer the lunge upward");
        // Heading: yaw 0 is +Z.
        assertTrue(level[2] > 0.5 && Math.abs(level[0]) < 1e-9);
    }

    @Test
    void lookingStraightDownIsCappedSoItKeepsAForwardHeading() {
        double[] d = LegFormsMath.lungeDirection(0.0, 90.0);
        assertEquals(-Math.sin(Math.toRadians(LegFormsMath.MAX_DIVE_DEGREES)), d[1], 1e-9);
        assertTrue(d[2] > 0.2, "a forward component must remain: " + d[2]);
    }

    @Test
    void theLungeHeadingFollowsTheYaw() {
        // yaw 90 faces -X; yaw -90 faces +X; yaw 180 faces -Z.
        assertTrue(LegFormsMath.lungeDirection(90.0, 40.0)[0] < -0.5);
        assertTrue(LegFormsMath.lungeDirection(-90.0, 40.0)[0] > 0.5);
        assertTrue(LegFormsMath.lungeDirection(180.0, 40.0)[2] < -0.5);
    }

    @Test
    void theLungeIsAUnitDirectionTimesTheClampedSpeed() {
        assertEquals(1.0, len(LegFormsMath.lungeDirection(33.0, 50.0)), 1e-9);
        assertEquals(LegFormsMath.LUNGE_SPEED, len(LegFormsMath.lungeVelocity(33.0, 50.0, LegFormsMath.LUNGE_SPEED)), 1e-9);
        assertEquals(LegFormsMath.MAX_LUNGE_SPEED, len(LegFormsMath.lungeVelocity(33.0, 50.0, 50.0)), 1e-9,
                "an absurd requested speed is clamped to the ceiling");
        assertEquals(0.0, len(LegFormsMath.lungeVelocity(33.0, 50.0, -3.0)), 1e-9, "never a reversed lunge");
        for (double bad : new double[] {Double.NaN, Double.POSITIVE_INFINITY}) {
            assertEquals(0.0, len(LegFormsMath.lungeVelocity(33.0, 50.0, bad)), 1e-9);
            double[] v = LegFormsMath.lungeVelocity(bad, bad, 1.0);
            assertTrue(Double.isFinite(v[0]) && Double.isFinite(v[1]) && Double.isFinite(v[2]));
            assertTrue(v[1] < 0.0);
        }
    }

    // ---- the fire bomb's slam ----------------------------------------------------------------

    @Test
    void theSlamIsADownwardDiveThatNeverSlowsOrReversesAFall() {
        assertEquals(-LegFormsMath.BOMB_SLAM_SPEED, LegFormsMath.slamVelocityY(0.0), EPS);
        assertEquals(-LegFormsMath.BOMB_SLAM_SPEED, LegFormsMath.slamVelocityY(0.5), EPS,
                "a rising caster is thrown down, never boosted up");
        assertEquals(-2.4, LegFormsMath.slamVelocityY(-2.4), EPS, "a faster fall is kept");
        assertEquals(-LegFormsMath.BOMB_SLAM_SPEED, LegFormsMath.slamVelocityY(Double.NaN), EPS);
    }

    // ---- launching a kicked creature ---------------------------------------------------------

    @Test
    void aKickedCreatureIsLaunchedToTheLaunchSpeed() {
        assertEquals(LegFormsMath.SOMERSAULT_LAUNCH,
                LegFormsMath.launchY(0.0, LegFormsMath.SOMERSAULT_LAUNCH, 0.0), EPS);
    }

    @Test
    void launchIsScaledByKnockbackResistance() {
        assertEquals(LegFormsMath.SOMERSAULT_LAUNCH * 0.5,
                LegFormsMath.launchY(0.0, LegFormsMath.SOMERSAULT_LAUNCH, 0.5), EPS);
        assertEquals(0.0, LegFormsMath.launchY(0.0, LegFormsMath.SOMERSAULT_LAUNCH, 1.0), EPS);
        assertEquals(LegFormsMath.SOMERSAULT_LAUNCH, LegFormsMath.launchY(0.0, LegFormsMath.SOMERSAULT_LAUNCH, -5.0), EPS,
                "negative resistance is clamped to none, never amplifies");
        assertEquals(0.0, LegFormsMath.launchY(0.0, LegFormsMath.SOMERSAULT_LAUNCH, 9.0), EPS);
    }

    @Test
    void launchNeverUndoesVanillaKnockbackAndNeverStacks() {
        double launch = LegFormsMath.SOMERSAULT_LAUNCH;
        // vanilla's own hurt knockback left it moving up at 0.4: the launch REPLACES it, not adds.
        assertEquals(launch, LegFormsMath.launchY(0.4, launch, 0.0), EPS);
        // a creature already flying faster keeps its speed
        assertEquals(1.5, LegFormsMath.launchY(1.5, launch, 0.0), EPS);
        // a creature falling is stopped and launched, not left falling
        assertEquals(launch, LegFormsMath.launchY(-0.8, launch, 0.0), EPS);
        // a repeated kick on a creature that is already launched changes nothing
        double once = LegFormsMath.launchY(0.0, launch, 0.0);
        assertEquals(once, LegFormsMath.launchY(once, launch, 0.0), EPS);
    }

    // ---- pushing a struck creature -----------------------------------------------------------

    @Test
    void pushIsDirectlyAlongTheGivenDirectionPlusLift() {
        double[] p = LegFormsMath.outwardPush(3.0, 4.0, 1.0, 0.3, 0.0);
        assertEquals(0.6, p[0], 1e-9);
        assertEquals(0.3, p[1], 1e-9);
        assertEquals(0.8, p[2], 1e-9);
    }

    @Test
    void pushIsScaledByResistanceAndClamped() {
        double[] half = LegFormsMath.outwardPush(1.0, 0.0, 1.0, 0.4, 0.5);
        assertEquals(0.5, half[0], 1e-9);
        assertEquals(0.2, half[1], 1e-9);
        double[] immune = LegFormsMath.outwardPush(1.0, 0.0, 1.0, 0.4, 1.0);
        assertEquals(0.0, immune[0], 1e-9);
        assertEquals(0.0, immune[1], 1e-9);
        double[] negative = LegFormsMath.outwardPush(1.0, 0.0, 1.0, 0.4, -3.0);
        assertEquals(1.0, negative[0], 1e-9, "negative resistance must not amplify the push");
        assertEquals(0.0, LegFormsMath.outwardPush(1.0, 0.0, 1.0, 0.4, 5.0)[0], 1e-9);
    }

    @Test
    void aTargetExactlyOnTheCentreIsLiftedNotNaN() {
        double[] p = LegFormsMath.outwardPush(0.0, 0.0, 0.5, 0.3, 0.0);
        assertEquals(0.0, p[0]);
        assertEquals(0.3, p[1], 1e-9);
        assertEquals(0.0, p[2]);
        for (double v : LegFormsMath.outwardPush(Double.NaN, 0.0, 0.5, 0.3, Double.NaN)) {
            assertTrue(Double.isFinite(v));
        }
    }

    // ---- the ring of fire --------------------------------------------------------------------

    @Test
    void ringPointsAreEvenlySpacedOnTheCircle() {
        double[][] pts = LegFormsMath.ringPoints(10.0, 20.0, 3.0, LegFormsMath.BOMB_RING_POINTS);
        assertEquals(LegFormsMath.BOMB_RING_POINTS, pts.length);
        assertEquals(13.0, pts[0][0], 1e-9);
        assertEquals(20.0, pts[0][1], 1e-9);
        for (double[] p : pts) {
            assertEquals(3.0, Math.hypot(p[0] - 10.0, p[1] - 20.0), 1e-9);
        }
        double expectedChord = 2 * 3.0 * Math.sin(Math.PI / pts.length);
        for (int i = 0; i < pts.length; i++) {
            double[] a = pts[i];
            double[] b = pts[(i + 1) % pts.length];
            assertEquals(expectedChord, Math.hypot(a[0] - b[0], a[1] - b[1]), 1e-9);
        }
    }

    @Test
    void ringPointsOfNothingIsEmpty() {
        assertEquals(0, LegFormsMath.ringPoints(0, 0, 3.0, 0).length);
        assertEquals(0, LegFormsMath.ringPoints(0, 0, 3.0, -4).length);
    }

    // ---- the balance the family promises -----------------------------------------------------

    @Test
    void theFourFormsAreOrderedByThePlansBalance() {
        assertTrue(LegFormsMath.SPIRAL_DAMAGE < LegFormsMath.SOMERSAULT_DAMAGE,
                "the area sweep hits everyone, so each hit is weaker than the single-target kick");
        assertEquals(LegFormsMath.SOMERSAULT_DAMAGE * 0.8f, LegFormsMath.SPIRAL_DAMAGE, 1e-6f);
        assertTrue(LegFormsMath.DROPKICK_DAMAGE > LegFormsMath.SOMERSAULT_DAMAGE);
        assertTrue(LegFormsMath.BOMB_DAMAGE > LegFormsMath.DROPKICK_DAMAGE);
        assertTrue(LegFormsMath.MAX_LUNGE_SPEED >= LegFormsMath.LUNGE_SPEED);
        assertTrue(LegFormsMath.MIN_DIVE_DEGREES < LegFormsMath.MAX_DIVE_DEGREES);
    }

    @Test
    void theKickStepCarriesAboutThreeQuartersOfABlockForwardAndNeverUp() {
        double[] s0 = LegFormsMath.kickStep(0.0);
        assertEquals(LegFormsMath.KICK_STEP_SPEED, s0[2], 1e-9, "yaw 0 faces +Z");
        assertEquals(0.0, s0[1], 0.0);
        assertEquals(LegFormsMath.KICK_STEP_SPEED, LegFormsMath.kickStep(90.0)[0] * -1, 1e-9, "yaw 90 faces -X");
        double blocks = LegFormsMath.KICK_STEP_SPEED / (1 - 0.6 * 0.91);
        assertTrue(blocks >= 0.5 && blocks <= 1.0, "a step of 0.5-1 block per kick, was " + blocks);
        assertEquals(0.0, LegFormsMath.kickStep(Double.NaN)[2], 0.0);
    }
}
