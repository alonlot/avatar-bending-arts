package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The pure maths and bounds of Jet Propulsion (Plan 1D task 14): fuel, flight, air walk, wall run. */
class JetPropulsionMathTest {

    private static double length(double[] v) {
        return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
    }

    // ---- fuel / duration ------------------------------------------------------------------

    @Test
    void flightTicksGrowWithChargeFromTheTapToTheCap() {
        assertEquals(JetPropulsionMath.FLIGHT_MIN_TICKS, JetPropulsionMath.flightTicks(0f));
        assertEquals(JetPropulsionMath.FLIGHT_MAX_TICKS, JetPropulsionMath.flightTicks(1f));
        int previous = -1;
        for (float c = 0f; c <= 1.0001f; c += 0.1f) {
            int t = JetPropulsionMath.flightTicks(c);
            assertTrue(t >= previous, "monotonic in charge");
            previous = t;
        }
    }

    @Test
    void flightTicksAreBoundedAndNanSafe() {
        assertEquals(JetPropulsionMath.FLIGHT_MAX_TICKS, JetPropulsionMath.flightTicks(50f));
        assertEquals(JetPropulsionMath.FLIGHT_MIN_TICKS, JetPropulsionMath.flightTicks(-50f));
        assertEquals(JetPropulsionMath.FLIGHT_MIN_TICKS, JetPropulsionMath.flightTicks(Float.NaN));
        assertEquals(JetPropulsionMath.FLIGHT_MIN_TICKS, JetPropulsionMath.flightTicks(Float.POSITIVE_INFINITY),
                "infinity is not a charge");
    }

    @Test
    void fuelIsGrantedUpToWhatIsLeftInTheTank() {
        assertEquals(40, JetPropulsionMath.grant(40, 0));
        assertEquals(40, JetPropulsionMath.grant(40, JetPropulsionMath.AIR_BUDGET_TICKS - 40));
        assertEquals(10, JetPropulsionMath.grant(40, JetPropulsionMath.AIR_BUDGET_TICKS - 10));
        assertEquals(0, JetPropulsionMath.grant(40, JetPropulsionMath.AIR_BUDGET_TICKS));
        assertEquals(0, JetPropulsionMath.grant(40, JetPropulsionMath.AIR_BUDGET_TICKS + 500));
        assertEquals(40, JetPropulsionMath.grant(40, -999), "a corrupt negative use cannot overfill the tank");
    }

    @Test
    void chainingJetsInMidAirRunsTheTankDryInABoundedNumberOfCasts() {
        int used = 0, casts = 0, totalThrust = 0;
        while (true) {
            int granted = JetPropulsionMath.grant(JetPropulsionMath.FLIGHT_MAX_TICKS,
                    JetPropulsionMath.fuelUsedAtCast(false, used));
            if (granted <= 0) break;
            used += granted;
            totalThrust += granted;
            casts++;
            assertTrue(casts < 10, "must run dry");
        }
        assertEquals(JetPropulsionMath.AIR_BUDGET_TICKS, totalThrust,
                "in total no more than the tank, however many casts");
    }

    @Test
    void aCastFromTheGroundRefillsTheTankAndAnAirborneCastDoesNot() {
        assertEquals(0, JetPropulsionMath.fuelUsedAtCast(true, 65));
        assertEquals(65, JetPropulsionMath.fuelUsedAtCast(false, 65));
        assertEquals(0, JetPropulsionMath.fuelUsedAtCast(false, -4));
    }

    @Test
    void aClientClaimOfBeingOnTheGroundRefillsOnlyWhenTheServerSeesSupport() {
        assertTrue(JetPropulsionMath.standsOnSolidGround(true, true));
        assertFalse(JetPropulsionMath.standsOnSolidGround(true, false), "onGround is client-reported: no support, no refill");
        assertFalse(JetPropulsionMath.standsOnSolidGround(false, true), "standing over a block but airborne (mid-hop): no refill");
        assertFalse(JetPropulsionMath.standsOnSolidGround(false, false));
        // End to end through the fuel decision: a spoofed flag with nothing below keeps the stored use.
        assertEquals(65, JetPropulsionMath.fuelUsedAtCast(JetPropulsionMath.standsOnSolidGround(true, false), 65));
        assertEquals(0, JetPropulsionMath.fuelUsedAtCast(JetPropulsionMath.standsOnSolidGround(true, true), 65));
    }

    @Test
    void slowFallIsTheThrustPlusATailAndAlwaysBounded() {
        assertEquals(40 + JetPropulsionMath.FLIGHT_SLOW_FALL_TAIL_TICKS,
                JetPropulsionMath.slowFallTicks(40, JetPropulsionMath.FLIGHT_SLOW_FALL_TAIL_TICKS));
        assertEquals(JetPropulsionMath.MAX_SLOW_FALL_TICKS, JetPropulsionMath.slowFallTicks(5000, 5000));
        assertEquals(0, JetPropulsionMath.slowFallTicks(-5, -5));
        assertTrue(JetPropulsionMath.AIR_BUDGET_TICKS + JetPropulsionMath.FLIGHT_SLOW_FALL_TAIL_TICKS
                <= JetPropulsionMath.MAX_SLOW_FALL_TICKS, "the whole tank plus a tail fits under the cap");
    }

    // ---- boost / flight -------------------------------------------------------------------

    @Test
    void theBoostPushesAlongTheAimAndLiftsMoreWithCharge() {
        double[] tap = JetPropulsionMath.boostVelocity(0, 0, 1, 0f);
        double[] full = JetPropulsionMath.boostVelocity(0, 0, 1, 1f);
        assertEquals(0.0, tap[0], 1e-12);
        assertTrue(tap[1] > 0 && tap[2] > 0);
        assertTrue(full[1] > tap[1], "a charged launch lifts higher");
        assertTrue(full[2] > tap[2], "and pushes harder");
    }

    @Test
    void theBoostIsCappedAtAnyChargeAndAimAndNeverNonFinite() {
        for (float charge : new float[] {0f, 0.5f, 1f, 9f, Float.NaN}) {
            for (double[] look : new double[][] {{0, 0, 1}, {1, 1, 0}, {0, 1, 0}, {0, 0, 0}, {Double.NaN, 0, 0}}) {
                double[] v = JetPropulsionMath.boostVelocity(look[0], look[1], look[2], charge);
                for (double c : v) assertTrue(Double.isFinite(c));
                assertTrue(length(v) <= JetPropulsionMath.MAX_BOOST_SPEED + 1e-9, "boost length " + length(v));
            }
        }
    }

    @Test
    void flightAcceleratesTowardTheLookAndNeverPastTheCaps() {
        double vx = 0, vy = 0, vz = 0;
        for (int i = 0; i < 400; i++) {
            double[] v = JetPropulsionMath.flightStep(vx, vy, vz, 0, 0, 1);
            vx = v[0];
            vy = v[1];
            vz = v[2];
            assertTrue(Math.hypot(vx, vz) <= JetPropulsionMath.MAX_FLIGHT_HORIZONTAL + 1e-9);
        }
        assertEquals(JetPropulsionMath.MAX_FLIGHT_HORIZONTAL, vz, 1e-9, "settles at the horizontal cap along the look");
        assertEquals(0.0, vx, 1e-9);
    }

    @Test
    void flightIsSteeredBytheLookVector() {
        double[] v = {0, 0, 0};
        for (int i = 0; i < 12; i++) v = JetPropulsionMath.flightStep(v[0], v[1], v[2], 1, 0, 0);
        assertTrue(v[0] > 0.3, "looking +X flies +X");
        double[] up = {0, 0, 0};
        for (int i = 0; i < 12; i++) up = JetPropulsionMath.flightStep(up[0], up[1], up[2], 0, 1, 0);
        assertTrue(up[1] > 0.3, "looking up climbs");
        assertTrue(up[1] <= JetPropulsionMath.MAX_FLIGHT_UP + 1e-9);
        double[] down = {0, 0, 0};
        for (int i = 0; i < 400; i++) down = JetPropulsionMath.flightStep(down[0], down[1], down[2], 0, -1, 0);
        assertEquals(-JetPropulsionMath.MAX_FLIGHT_DOWN, down[1], 1e-9, "the dive is capped too");
    }

    @Test
    void flightNeverProducesANonFiniteVelocityFromBadInput() {
        double[] v = JetPropulsionMath.flightStep(Double.NaN, Double.POSITIVE_INFINITY, 1e300,
                Double.NaN, 0, 0);
        for (double c : v) assertTrue(Double.isFinite(c));
        assertTrue(Math.hypot(v[0], v[2]) <= JetPropulsionMath.MAX_FLIGHT_HORIZONTAL + 1e-9);
        double[] still = JetPropulsionMath.flightStep(0, 0, 0, 0, 0, 0);
        assertArrayEquals(new double[] {0, 0, 0}, still, 0.0, "no aim, no motion: nothing is invented");
    }

    @Test
    void aMaxLengthFlightCoversABoundedDistance() {
        double[] v = JetPropulsionMath.boostVelocity(0, 0, 1, 1f);
        double x = 0, y = 0, z = 0;
        for (int t = 0; t < JetPropulsionMath.FLIGHT_MAX_TICKS; t++) {
            v = JetPropulsionMath.flightStep(v[0], v[1], v[2], 0, 0.3, 1);
            x += v[0];
            y += v[1];
            z += v[2];
        }
        assertTrue(Math.hypot(x, z) <= JetPropulsionMath.FLIGHT_MAX_TICKS * JetPropulsionMath.MAX_FLIGHT_HORIZONTAL + 1e-9);
        assertTrue(y <= JetPropulsionMath.FLIGHT_MAX_TICKS * JetPropulsionMath.MAX_FLIGHT_UP + 1e-9);
    }

    // ---- air walk -------------------------------------------------------------------------

    @Test
    void theAirWalkMovesAtWalkSpeedAlongTheLooksHorizontalPart() {
        double[] v = JetPropulsionMath.airWalkVelocity(10, 0, 5);
        assertEquals(0.0, v[0], 1e-12);
        assertEquals(JetPropulsionMath.AIR_WALK_SPEED, v[2], 1e-12);
        double[] up = JetPropulsionMath.airWalkVelocity(10, 0, 0);
        assertEquals(0.0, up[0], 0.0, "looking straight up or down: no horizontal walk");
        assertEquals(0.0, up[2], 0.0);
    }

    @Test
    void aWholeStepPeriodHoldsTheWalkersHeight() {
        // After the lift-off first period, each period's bob sums to zero: a LEVEL walk, not a climb.
        double sum = 0;
        for (int t = JetPropulsionMath.STEP_PERIOD; t < 2 * JetPropulsionMath.STEP_PERIOD; t++) {
            sum += JetPropulsionMath.airWalkVelocity(t, 0, 1)[1];
        }
        assertEquals(0.0, sum, 1e-9);
        // And over the whole walk the net rise is just the lift-off, however long the walk lasts.
        double net = 0, peak = 0;
        for (int t = 0; t < JetPropulsionMath.AIR_WALK_TICKS; t++) {
            net += JetPropulsionMath.airWalkVelocity(t, 0, 1)[1];
            peak = Math.max(peak, net);
        }
        assertEquals(JetPropulsionMath.START_LIFT * JetPropulsionMath.STEP_PERIOD, net, 0.5,
                "net height gain is the first-period lift only (+/- a step's bob)");
        assertTrue(peak < 2.0, "the bob never carries the walker far up: " + peak);
    }

    @Test
    void theFirstPeriodLiftsTheWalkerOffTheGround() {
        double rise = 0;
        for (int t = 0; t < JetPropulsionMath.STEP_PERIOD; t++) rise += JetPropulsionMath.airWalkVelocity(t, 0, 1)[1];
        assertTrue(rise > 0.5, "a walk begun on the ground must leave it: " + rise);
    }

    @Test
    void aStepBurstsOnTheFirstTickOfEachPeriod() {
        assertTrue(JetPropulsionMath.isStepTick(0));
        assertFalse(JetPropulsionMath.isStepTick(1));
        assertTrue(JetPropulsionMath.isStepTick(JetPropulsionMath.STEP_PERIOD));
        assertFalse(JetPropulsionMath.isStepTick(JetPropulsionMath.STEP_PERIOD + 1));
    }

    // ---- wall run -------------------------------------------------------------------------

    @Test
    void theWallRunClimbsAndPressesIntoTheWall() {
        double[] v = JetPropulsionMath.wallRunVelocity(0, 1); // wall toward +Z
        assertEquals(JetPropulsionMath.CLIMB_SPEED, v[1], 1e-12);
        assertEquals(JetPropulsionMath.WALL_PRESS, v[2], 1e-12);
        assertEquals(0.0, v[0], 1e-12);
        double[] west = JetPropulsionMath.wallRunVelocity(-1, 0);
        assertEquals(-JetPropulsionMath.WALL_PRESS, west[0], 1e-12);
    }

    @Test
    void aWholeWallRunClimbsABoundedHeight() {
        double height = JetPropulsionMath.WALL_RUN_TICKS * JetPropulsionMath.CLIMB_SPEED;
        assertTrue(height < 8.0, "a wall run is a few blocks, not a ladder to the sky: " + height);
        assertTrue(height > 4.0);
    }

    @Test
    void aWallRunLastsAboutOneToOneAndAHalfSecondsOnAFiveBlockWall() {
        double seconds = (5.0 - 0.9) / JetPropulsionMath.CLIMB_SPEED / 20.0; // chest from 0.9 up to the top at 5
        assertTrue(seconds >= 1.0 && seconds <= 1.5, "the climb is visible for about 1-1.5 s: " + seconds);
    }

    @Test
    void theWallRunComesDownOnFootJetBrakingPulsesNotALongSlowFall() {
        assertTrue(JetPropulsionMath.WALL_RUN_SLOW_FALL_TAIL_TICKS <= 6, "no long Slow Fall tail");
        assertTrue(JetPropulsionMath.WALL_DESCENT_TICKS > 0 && JetPropulsionMath.WALL_DESCENT_TICKS <= 60);
        assertFalse(JetPropulsionMath.isBrakeTick(0));
        assertTrue(JetPropulsionMath.isBrakeTick(JetPropulsionMath.BRAKE_PERIOD));
        assertTrue(JetPropulsionMath.BRAKE_FALL_SPEED > 0 && JetPropulsionMath.BRAKE_FALL_SPEED < 0.3);
    }

    @Test
    void theVaultHopsUpAndOntoTheLedge() {
        double[] v = JetPropulsionMath.vaultVelocity(1, 0);
        assertEquals(JetPropulsionMath.VAULT_UP, v[1], 1e-12);
        assertEquals(JetPropulsionMath.VAULT_FORWARD, v[0], 1e-12);
        double[] none = JetPropulsionMath.vaultVelocity(0, 0);
        assertEquals(0.0, none[0], 0.0, "no wall direction: no forward push is invented");
        assertEquals(JetPropulsionMath.VAULT_UP, none[1], 1e-12);
    }

    @Test
    void everyDurationFitsInsideTheTank() {
        assertTrue(JetPropulsionMath.FLIGHT_MAX_TICKS <= JetPropulsionMath.AIR_BUDGET_TICKS);
        assertTrue(JetPropulsionMath.AIR_WALK_TICKS <= JetPropulsionMath.AIR_BUDGET_TICKS);
        assertTrue(JetPropulsionMath.WALL_RUN_TICKS <= JetPropulsionMath.AIR_BUDGET_TICKS);
    }
}
