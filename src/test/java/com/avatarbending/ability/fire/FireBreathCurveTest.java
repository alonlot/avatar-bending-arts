package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Breathing's numbers: the cone's width by charge, the flame front, the smokescreen rhythm. */
class FireBreathCurveTest {

    @Test
    void aTapIsTheBaseWidthAndAFullChargeIsTheChargedWidth() {
        assertEquals(1.0, FireBreathCurve.coneRadius(0f), 1e-12, "the plan's base width");
        assertEquals(2.5, FireBreathCurve.coneRadius(1f), 1e-12, "the plan's charged width");
        assertEquals(1.75, FireBreathCurve.coneRadius(0.5f), 1e-12, "half charge is half way");
    }

    @Test
    void holdingLongerIsStrictlyWiderAndClamped() {
        double previous = FireBreathCurve.coneRadius(0f);
        for (int i = 1; i <= 10; i++) {
            double now = FireBreathCurve.coneRadius(i / 10f);
            assertTrue(now > previous, "charge " + i / 10f + " must be wider than the one before");
            previous = now;
        }
        assertEquals(FireBreathCurve.CONE_BASE_RADIUS, FireBreathCurve.coneRadius(-2f), 1e-12);
        assertEquals(FireBreathCurve.CONE_CHARGED_RADIUS, FireBreathCurve.coneRadius(9f), 1e-12);
        assertEquals(FireBreathCurve.CONE_BASE_RADIUS, FireBreathCurve.coneRadius(Float.NaN), 1e-12, "NaN counts as a tap");
    }

    @Test
    void theWallIsWiderAndLongerAndLongerLivedThanAnUnchargedCone() {
        assertTrue(FireBreathCurve.WALL_RADIUS > FireBreathCurve.coneRadius(0f));
        assertTrue(FireBreathCurve.WALL_LENGTH > FireBreathCurve.CONE_LENGTH);
        assertTrue(FireBreathCurve.WALL_LIFE_TICKS > FireBreathCurve.CONE_LIFE_TICKS);
        assertTrue(FireBreathCurve.WALL_BLOCK_CAP > FireBreathCurve.CONE_BLOCK_CAP);
    }

    @Test
    void theFlameFrontAdvancesOverExactlyFrontTicksThenStaysFull() {
        assertEquals(0.0, FireBreathCurve.frontFraction(0), 0.0);
        assertEquals(0.0, FireBreathCurve.frontFraction(-3), 0.0);
        double previous = 0.0;
        for (int age = 1; age < FireBreathCurve.FRONT_TICKS; age++) {
            double f = FireBreathCurve.frontFraction(age);
            assertTrue(f > previous && f < 1.0, "age " + age + " is part-way: " + f);
            previous = f;
        }
        assertEquals(1.0, FireBreathCurve.frontFraction(FireBreathCurve.FRONT_TICKS), 0.0);
        assertEquals(1.0, FireBreathCurve.frontFraction(500), 0.0);
    }

    @Test
    void reachIsTheFrontAdvanceStoppedByAWall() {
        double length = FireBreathCurve.CONE_LENGTH;
        assertEquals(length, FireBreathCurve.reach(length, 10, -1.0), 1e-12, "no wall: the full length");
        assertEquals(length, FireBreathCurve.reach(length, 10, Double.NaN), 1e-12, "NaN wall distance = no wall");
        assertEquals(length / 3.0, FireBreathCurve.reach(length, 1, -1.0), 1e-12, "first tick: a third of the length");
        assertEquals(2.0, FireBreathCurve.reach(length, 10, 2.0), 1e-12, "a wall 2 blocks away stops the flame there");
        assertEquals(length / 3.0, FireBreathCurve.reach(length, 1, 4.0), 1e-12, "a far wall does not shorten the front");
        assertEquals(0.0, FireBreathCurve.reach(length, 10, 0.0), 1e-12, "a wall at the mouth leaves no flame");
        assertEquals(length, FireBreathCurve.reach(length, 10, 99.0), 1e-12, "never past the length");
        assertEquals(0.0, FireBreathCurve.reach(length, 0, -1.0), 1e-12, "nothing before the first tick");
    }

    @Test
    void theSmokeBlindsOnItsFirstTickAndEveryRefreshAfterwardsAndNeverBefore() {
        assertFalse(FireBreathCurve.smokeRefreshes(0));
        assertFalse(FireBreathCurve.smokeRefreshes(-5));
        assertTrue(FireBreathCurve.smokeRefreshes(1), "the cloud blinds at once");
        assertFalse(FireBreathCurve.smokeRefreshes(2));
        assertFalse(FireBreathCurve.smokeRefreshes(FireBreathCurve.SMOKE_REFRESH_TICKS));
        assertTrue(FireBreathCurve.smokeRefreshes(1 + FireBreathCurve.SMOKE_REFRESH_TICKS));
        int refreshes = 0;
        for (int age = 1; age <= FireBreathCurve.SMOKE_LIFE_TICKS; age++) {
            if (FireBreathCurve.smokeRefreshes(age)) refreshes++;
        }
        assertEquals(3, refreshes, "a 30 tick cloud refreshes at ticks 1, 11 and 21");
        assertTrue(FireBreathCurve.SMOKE_BLIND_TICKS > FireBreathCurve.SMOKE_REFRESH_TICKS,
                "the blindness must outlast the gap between refreshes or creatures flicker back to sight");
    }

    @Test
    void aConeRedrawsEveryTickButAFixedWallOrCloudOnlyWhileItsFrontAdvances() {
        for (int age = 1; age <= 20; age++) assertTrue(FireBreathCurve.redrawsOn(true, age), "a cone follows the head at age " + age);
        for (int age = 1; age <= FireBreathCurve.FRONT_TICKS; age++) assertTrue(FireBreathCurve.redrawsOn(false, age));
        for (int age = FireBreathCurve.FRONT_TICKS + 1; age <= 30; age++) {
            assertFalse(FireBreathCurve.redrawsOn(false, age), "a fixed breath just holds at age " + age);
        }
    }

    @Test
    void theCloudCentreIsAheadOfTheCasterButPulledBackFromAWall() {
        assertEquals(FireBreathCurve.SMOKE_FORWARD, FireBreathCurve.smokeOffset(-1.0), 1e-12, "open air: the full offset");
        assertEquals(FireBreathCurve.SMOKE_FORWARD, FireBreathCurve.smokeOffset(Double.NaN), 1e-12);
        assertEquals(FireBreathCurve.SMOKE_FORWARD, FireBreathCurve.smokeOffset(50.0), 1e-12, "a far wall changes nothing");
        assertEquals(1.2, FireBreathCurve.smokeOffset(1.5), 1e-12, "a wall 1.5 away: centre 0.3 short of it");
        assertEquals(0.0, FireBreathCurve.smokeOffset(0.1), 1e-12, "a wall at the face: the cloud sits on the caster, never behind");
        assertEquals(0.0, FireBreathCurve.smokeOffset(0.0), 1e-12);
    }

    @Test
    void theSmokeAndTheBreathAgreeOnWhatTheyOwe() {
        assertEquals(2.5f, FireBreathCurve.DAMAGE, 0f, "the plan's damage");
        assertTrue(FireBreathCurve.IGNITE_SECONDS > 0);
        assertTrue(FireBreathCurve.SMOKE_LIFE_TICKS >= FireBreathCurve.WALL_LIFE_TICKS, "the cloud lasts longest: it masks a retreat");
        assertTrue(FireBreathCurve.SMOKE_RADIUS > FireBreathCurve.CONE_CHARGED_RADIUS);
        assertTrue(FireBreathCurve.SMOKE_LIFE_TICKS < 200, "below the client's 200 tick sustained lease: it never needs renewing");
    }
}
