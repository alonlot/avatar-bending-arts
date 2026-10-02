package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Steering maths of a homing projectile (Fire Stream's tracking missile, Plan 1D task 6). */
class HomingMathTest {

    private static final double EPS = 1e-9;
    private static final double[] FORWARD = {0, 0, 1};

    private static double[] dir(double yawDegrees, double pitchDegrees) {
        double y = Math.toRadians(yawDegrees), p = Math.toRadians(pitchDegrees);
        return new double[] {Math.sin(y) * Math.cos(p), Math.sin(p), Math.cos(y) * Math.cos(p)};
    }

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    @Test
    void aTargetWithinTheTurnLimitIsPointedAtExactly() {
        double[] to = dir(10, 0);
        double[] r = HomingMath.steer(FORWARD, to, Math.toRadians(15));
        assertArrayEquals(to, r, 1e-9);
    }

    @Test
    void aTargetBeyondTheTurnLimitIsTurnedTowardByExactlyTheLimit() {
        double[] to = dir(60, 0);
        double limit = Math.toRadians(15);
        double[] r = HomingMath.steer(FORWARD, to, limit);
        assertEquals(limit, HomingMath.angleBetween(FORWARD, r), 1e-9, "turned by exactly the limit");
        assertEquals(Math.toRadians(60) - limit, HomingMath.angleBetween(r, to), 1e-9,
                "and that turn was TOWARD the target");
    }

    @Test
    void theHeadingStaysInTheFlatPlaneOfHeadingAndTarget() {
        // Forward and a target to the right and up: the turned heading must lie on the arc between them.
        double[] to = dir(40, 30);
        double[] r = HomingMath.steer(FORWARD, to, Math.toRadians(10));
        // Triple product of (heading, target, result) is zero when the three are coplanar.
        double triple = FORWARD[0] * (to[1] * r[2] - to[2] * r[1])
                - FORWARD[1] * (to[0] * r[2] - to[2] * r[0])
                + FORWARD[2] * (to[0] * r[1] - to[1] * r[0]);
        assertEquals(0.0, triple, 1e-9);
    }

    @Test
    void theResultIsAlwaysAUnitVectorEvenForAnUnnormalisedInput() {
        double[] r = HomingMath.steer(new double[] {0, 0, 5}, new double[] {30, 0, 4}, Math.toRadians(7));
        assertEquals(1.0, length(r), EPS);
        double[] close = HomingMath.steer(new double[] {0, 0, 5}, new double[] {0.1, 0, 4}, Math.toRadians(45));
        assertEquals(1.0, length(close), EPS);
    }

    @Test
    void repeatedSteeringConvergesWithoutEverOvershooting() {
        double[] to = dir(-80, 25);
        double[] h = FORWARD;
        double prev = HomingMath.angleBetween(h, to);
        for (int i = 0; i < 20; i++) {
            h = HomingMath.steer(h, to, Math.toRadians(12));
            double now = HomingMath.angleBetween(h, to);
            assertTrue(now <= prev + 1e-9, "never turns away from a fixed target, step " + i);
            prev = now;
        }
        assertEquals(0.0, prev, 1e-6, "arrives exactly on the target direction");
    }

    @Test
    void aTargetDeadAsternStillTurnsInsteadOfStalling() {
        double limit = Math.toRadians(20);
        double[] r = HomingMath.steer(FORWARD, new double[] {0, 0, -1}, limit);
        assertEquals(limit, HomingMath.angleBetween(FORWARD, r), 1e-9);
        assertEquals(1.0, length(r), EPS);
        // ...also for a vertical heading, where the fallback axis must differ.
        double[] up = {0, 1, 0};
        double[] r2 = HomingMath.steer(up, new double[] {0, -1, 0}, limit);
        assertEquals(limit, HomingMath.angleBetween(up, r2), 1e-9);
    }

    @Test
    void degenerateInputLeavesTheHeadingAlone() {
        assertArrayEquals(FORWARD, HomingMath.steer(FORWARD, new double[] {0, 0, 0}, 0.3), EPS, "zero offset");
        assertArrayEquals(FORWARD, HomingMath.steer(FORWARD, new double[] {Double.NaN, 0, 1}, 0.3), EPS, "NaN offset");
        assertArrayEquals(FORWARD, HomingMath.steer(FORWARD, dir(50, 0), 0.0), EPS, "zero turn rate");
        assertArrayEquals(FORWARD, HomingMath.steer(FORWARD, dir(50, 0), -1.0), EPS, "negative turn rate");
        assertArrayEquals(FORWARD, HomingMath.steer(FORWARD, dir(50, 0), Double.NaN), EPS, "NaN turn rate");
        assertArrayEquals(new double[] {0, 0, 0}, HomingMath.steer(new double[] {0, 0, 0}, dir(50, 0), 0.3), EPS,
                "nothing to steer");
        assertArrayEquals(FORWARD, HomingMath.steer(new double[] {0, 0, 3}, new double[] {0, 0, 0}, 0.3), EPS,
                "an unnormalised heading is returned normalised");
    }

    @Test
    void angleBetweenIsSymmetricAndBounded() {
        assertEquals(0.0, HomingMath.angleBetween(FORWARD, new double[] {0, 0, 9}), 1e-9);
        assertEquals(Math.PI / 2, HomingMath.angleBetween(FORWARD, new double[] {1, 0, 0}), 1e-9);
        assertEquals(Math.PI, HomingMath.angleBetween(FORWARD, new double[] {0, 0, -2}), 1e-9);
        assertEquals(HomingMath.angleBetween(dir(10, 5), dir(70, -20)),
                HomingMath.angleBetween(dir(70, -20), dir(10, 5)), 1e-12);
        assertEquals(Math.PI / 2, HomingMath.angleBetween(FORWARD, new double[] {0, 0, 0}), 1e-12,
                "no direction means no preference");
    }

    @Test
    void theLockIsKeptUpToAndIncludingTheLimitThenDropped() {
        double max = Math.toRadians(100);
        assertTrue(HomingMath.keepsLock(0.0, max));
        assertTrue(HomingMath.keepsLock(max, max), "inclusive");
        assertFalse(HomingMath.keepsLock(max + 1e-6, max), "a target well behind the nose is dropped");
        assertFalse(HomingMath.keepsLock(Double.NaN, max), "NaN never keeps a lock");
    }
}
