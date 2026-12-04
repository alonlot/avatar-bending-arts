package com.avatarbending.ability.fire;

import com.avatarbending.primitive.HomingMath;
import com.avatarbending.primitive.ProjectileMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The charge curve of Fire Stream and the constants of its tracking missile (Plan 1D task 6). */
class FireStreamCurveTest {

    private static final double EPS = 1e-6;

    @Test
    void rangeRunsFromTheTapToTheFullTorrent() {
        assertEquals(14.0, FireStreamCurve.range(0f), EPS);
        assertEquals(26.0, FireStreamCurve.range(1f), EPS);
        assertEquals(20.0, FireStreamCurve.range(0.5f), EPS);
    }

    @Test
    void damageRunsFromFourToTen() {
        assertEquals(4f, FireStreamCurve.damage(0f), EPS);
        assertEquals(10f, FireStreamCurve.damage(1f), EPS);
    }

    @Test
    void everyDimensionRisesStrictlyWithCharge() {
        for (int i = 0; i < 10; i++) {
            float lo = i / 10f, hi = (i + 1) / 10f;
            assertTrue(FireStreamCurve.range(hi) > FireStreamCurve.range(lo), "range at " + hi);
            assertTrue(FireStreamCurve.damage(hi) > FireStreamCurve.damage(lo), "damage at " + hi);
            assertTrue(FireStreamCurve.radius(hi) > FireStreamCurve.radius(lo), "radius at " + hi);
        }
        assertTrue(FireStreamCurve.igniteSeconds(1f) > FireStreamCurve.igniteSeconds(0f));
    }

    @Test
    void aTapStopsAtOneTargetAndATorrentPunchesThroughThree() {
        assertEquals(1, FireStreamCurve.maxTargets(0f));
        assertEquals(2, FireStreamCurve.maxTargets(0.5f));
        assertEquals(3, FireStreamCurve.maxTargets(1f));
        assertEquals(1, FireStreamCurve.maxTargets(0.49f), "no rounding up below the halfway point");
    }

    @Test
    void theBlockCapIsThePlanSixAtFullChargeAndNeverMore() {
        assertEquals(3, FireStreamCurve.blockCap(0f));
        assertEquals(6, FireStreamCurve.blockCap(1f), "the plan cap of 6 blocks");
        for (int i = 0; i <= 20; i++) {
            int cap = FireStreamCurve.blockCap(i / 20f);
            assertTrue(cap >= 3 && cap <= 6, "cap " + cap);
        }
        assertEquals(6, FireStreamCurve.blockCap(5f), "charge above 1 is clamped");
    }

    @Test
    void everyMethodClampsChargeAndTreatsNaNAsATap() {
        assertEquals(FireStreamCurve.range(0f), FireStreamCurve.range(Float.NaN), EPS);
        assertEquals(FireStreamCurve.range(1f), FireStreamCurve.range(7f), EPS);
        assertEquals(FireStreamCurve.damage(0f), FireStreamCurve.damage(-3f), EPS);
        assertEquals(FireStreamCurve.maxTargets(0f), FireStreamCurve.maxTargets(Float.NaN));
        assertEquals(FireStreamCurve.maxTargets(1f), FireStreamCurve.maxTargets(Float.POSITIVE_INFINITY));
        assertEquals(FireStreamCurve.blockCap(0f), FireStreamCurve.blockCap(Float.NaN));
        assertEquals(FireStreamCurve.igniteSeconds(0f), FireStreamCurve.igniteSeconds(Float.NaN));
    }

    @Test
    void nearestHitsAreOrderedByDistanceAndCappedAtMax() {
        double[] t = {0.8, 0.2, 0.5, 0.95};
        assertArrayEquals(new int[] {1}, FireStreamCurve.nearestHits(t, 1));
        assertArrayEquals(new int[] {1, 2, 0}, FireStreamCurve.nearestHits(t, 3));
        assertArrayEquals(new int[] {1, 2, 0, 3}, FireStreamCurve.nearestHits(t, 10));
    }

    @Test
    void nearestHitsSkipMissesAndKeepTheLowerIndexOnATie() {
        double[] t = {-1.0, 0.4, Double.NaN, 0.4, 0.0};
        assertArrayEquals(new int[] {4, 1, 3}, FireStreamCurve.nearestHits(t, 5),
                "-1 and NaN are misses; a hit at t=0 (starting inside the box) counts");
        assertArrayEquals(new int[0], FireStreamCurve.nearestHits(t, 0));
        assertArrayEquals(new int[0], FireStreamCurve.nearestHits(new double[] {-1, -1}, 3));
        assertArrayEquals(new int[0], FireStreamCurve.nearestHits(new double[0], 3));
    }

    @Test
    void igniteDistancesStepAlongTheJetAndStayStrictlyInsideIt() {
        assertArrayEquals(new double[] {1.0, 2.0}, FireStreamCurve.igniteDistances(3.0, 1.0), 1e-12,
                "the end point itself is the impact, not a path sample");
        assertArrayEquals(new double[] {1.0, 2.0, 3.0}, FireStreamCurve.igniteDistances(3.5, 1.0), 1e-12);
        assertEquals(13, FireStreamCurve.igniteDistances(14.0, 1.0).length);
        for (double d : FireStreamCurve.igniteDistances(26.0, FireStreamCurve.IGNITE_SPACING)) {
            assertTrue(d > 0 && d < 26.0);
        }
    }

    @Test
    void igniteDistancesAreEmptyForADegenerateJetOrSpacing() {
        assertEquals(0, FireStreamCurve.igniteDistances(1.0, 1.0).length);
        assertEquals(0, FireStreamCurve.igniteDistances(0.2, 1.0).length);
        assertEquals(0, FireStreamCurve.igniteDistances(10.0, 0.0).length);
        assertEquals(0, FireStreamCurve.igniteDistances(10.0, -1.0).length);
        assertEquals(0, FireStreamCurve.igniteDistances(10.0, Double.NaN).length);
        assertEquals(0, FireStreamCurve.igniteDistances(Double.NaN, 1.0).length);
        assertEquals(0, FireStreamCurve.igniteDistances(Double.POSITIVE_INFINITY, 1.0).length);
    }

    @Test
    void theMissileLivesLongEnoughToFlyItsWholeRange() {
        assertTrue(FireStreamCurve.trackLifeTicks() * FireStreamCurve.TRACK_SPEED >= FireStreamCurve.TRACK_RANGE);
        assertTrue(FireStreamCurve.trackLifeTicks() <= ProjectileMath.MAX_LIFE_TICKS);
    }

    // ------------------------------------------------------------------------------------
    // The tracking constants, integrated: a target at the edge of the lock cone must be REACHABLE
    // by a missile steered with the real HomingMath at the real turn rate, or the lock cone
    // promises a target the missile cannot hit. (A turn circle of radius speed/omega bounds how
    // close a wide-angle target can be.)
    // ------------------------------------------------------------------------------------

    /** Flies a missile from the origin along +Z, steering at the target centre with the real
     *  constants; returns the tick it first touches the target's box, or -1. */
    private static int ticksToReach(double targetX, double targetZ) {
        double speed = FireStreamCurve.TRACK_SPEED;
        double turn = Math.toRadians(FireStreamCurve.TRACK_TURN_DEGREES_PER_TICK);
        double reach = 0.3 + FireStreamCurve.TRACK_HIT_RADIUS; // half a husk-width + the missile radius
        double[] h = {0, 0, 1};
        double x = 0, z = 0;
        for (int tick = 1; tick <= FireStreamCurve.trackLifeTicks(); tick++) {
            double[] to = {targetX - x, 0, targetZ - z};
            if (!HomingMath.keepsLock(HomingMath.angleBetween(h, to), Math.toRadians(100))) return -1;
            h = HomingMath.steer(h, to, turn);
            double nx = x + h[0] * speed, nz = z + h[2] * speed;
            double t = ProjectileMath.segmentBoxEntry(x, 0, z, nx, 0, nz,
                    targetX - reach, -1, targetZ - reach, targetX + reach, 1, targetZ + reach);
            if (t >= 0) return tick;
            x = nx;
            z = nz;
        }
        return -1;
    }

    @Test
    void aTargetAtTheEdgeOfTheLockConeIsReachedFromSixBlocksOut() {
        double edge = Math.toRadians(FireStreamCurve.LOCK_HALF_ANGLE_DEGREES);
        for (double dist : new double[] {6, 10, 15, FireStreamCurve.LOCK_RANGE}) {
            int ticks = ticksToReach(Math.sin(edge) * dist, Math.cos(edge) * dist);
            assertTrue(ticks > 0, "a target " + dist + " blocks away at the cone edge must be reachable");
        }
    }

    @Test
    void anOffAxisTargetIsMissedByAMissileThatDoesNotSteer() {
        // The premise of the tracking GameTest: the same off-axis target (2 blocks to the side, 7 out)
        // is NOT hit by a straight flight, so a hit proves the curve.
        double z = 0, reach = 0.8;
        boolean hit = false;
        for (int tick = 1; tick <= FireStreamCurve.trackLifeTicks(); tick++) {
            double nz = z + FireStreamCurve.TRACK_SPEED;
            if (ProjectileMath.segmentBoxEntry(0, 0, z, 0, 0, nz, 2 - reach, -1, 7 - reach, 2 + reach, 1, 7 + reach) >= 0) {
                hit = true;
            }
            z = nz;
        }
        assertFalse(hit, "a straight missile misses a target two blocks off its line");
        assertTrue(ticksToReach(2, 7) > 0, "while the steered missile reaches that same target");
    }

    // ---- creatures behind the caster (review fix): the sweep starts at the muzzle and skips them ----

    @Test
    void theSweepStartsAheadOfTheEyeButNeverBeyondTheJetsEnd() {
        assertEquals(FireStreamCurve.SWEEP_START, FireStreamCurve.sweepStart(10.0), EPS);
        assertTrue(FireStreamCurve.SWEEP_START > 0.0, "the sweep must not start at the eye");
        assertEquals(0.1, FireStreamCurve.sweepStart(0.1), EPS, "a wall nearer than the muzzle caps it");
        assertEquals(0.0, FireStreamCurve.sweepStart(-1.0), EPS);
        assertEquals(0.0, FireStreamCurve.sweepStart(Double.NaN), EPS);
    }

    @Test
    void aTorrentThatSweptFromTheEyeReachedBackToACreatureBehindTheCasterButTheMuzzleSweepDoesNot() {
        // Eye at the origin, look +Z, full-charge half-width. A husk (0.6 wide) whose centre is 0.9
        // behind the eye: its box z in [-1.2, -0.6], inflated by the torrent radius it reaches z +0.2.
        float radius = FireStreamCurve.radius(1f);
        double z0 = -0.9 - 0.3 - radius, z1 = -0.9 + 0.3 + radius;
        double entryFromEye = ProjectileMath.segmentBoxEntry(0, 0, 0, 0, 0, 14,
                -0.3 - radius, -1, z0, 0.3 + radius, 1, z1);
        assertTrue(entryFromEye >= 0, "the bug: a sweep from the eye starts inside the inflated box (t = 0)");
        double start = FireStreamCurve.sweepStart(14.0);
        double entryFromMuzzle = ProjectileMath.segmentBoxEntry(0, 0, start, 0, 0, 14,
                -0.3 - radius, -1, z0, 0.3 + radius, 1, z1);
        assertEquals(ProjectileMath.MISS, entryFromMuzzle, 0.0, "a sweep from the muzzle never reaches it");
        assertFalse(FireStreamCurve.isAhead(0, -0.65, -0.9, 0, 0, 1), "and its centre is behind the caster");
    }

    @Test
    void aCreatureIsAheadWhenItsCentreIsInFrontOrExactlyBesideTheCaster() {
        assertTrue(FireStreamCurve.isAhead(0, 0, 5, 0, 0, 1));
        assertTrue(FireStreamCurve.isAhead(2, 0, 0, 0, 0, 1), "exactly beside (dot 0) counts as ahead");
        assertFalse(FireStreamCurve.isAhead(0, 0, -0.01, 0, 0, 1));
        assertFalse(FireStreamCurve.isAhead(3, 0, -4, 0, 0, 1));
        // A tilted look: straight below a caster who looks down is ahead, straight above is behind.
        double s = Math.sqrt(0.5);
        assertTrue(FireStreamCurve.isAhead(0, -2, 0, 0, -s, s));
        assertFalse(FireStreamCurve.isAhead(0, 2, 0, 0, -s, s));
        assertFalse(FireStreamCurve.isAhead(Double.NaN, 0, 0, 0, 0, 1));
    }

    @Test
    void aTapIsOneBurstAndAFullTorrentKeepsFlowingForTheWholeHoldAboutTwoAndAHalfSeconds() {
        assertEquals(0, FireStreamCurve.flowTicks(0f));
        assertEquals(0, FireStreamCurve.flowPulses(0f).length, "a tap has no further pulses");
        assertEquals(FireStreamCurve.FULL_FLOW_TICKS, FireStreamCurve.flowTicks(1f));
        int[] pulses = FireStreamCurve.flowPulses(1f);
        assertTrue(pulses.length >= 3, "the full torrent is re-drawn several times");
        for (int i = 1; i < pulses.length; i++) {
            assertEquals(FireStreamCurve.FLOW_PULSE_TICKS, pulses[i] - pulses[i - 1], "evenly spaced");
        }
        // The last pulse still has a ~16-tick life: the jet is on screen for 2.5 s or more after the strike.
        double seconds = (pulses[pulses.length - 1] + 16) / 20.0;
        assertTrue(seconds >= 2.5 && seconds <= 3.5, "visible flow " + seconds + " s");
        assertTrue(FireStreamCurve.flowTicks(0.5f) > 0 && FireStreamCurve.flowTicks(0.5f) < FireStreamCurve.flowTicks(1f));
        assertEquals(FireStreamCurve.flowTicks(1f), FireStreamCurve.flowTicks(7f), "charge is clamped");
        assertEquals(0, FireStreamCurve.flowTicks(Float.NaN));
        assertTrue(FireStreamCurve.FLOW_PULSE_TICKS <= com.avatarbending.server.DelayedCasts.MAX_DELAY_TICKS,
                "each chained pulse is within the cast-beat queue bound");
    }
}
