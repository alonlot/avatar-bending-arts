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
    void theWallsBandRisesHoldsHalfASecondThenSinksAndItsGroundFlamesLastFortyTicks() {
        assertEquals(0f, FireBreathCurve.wallBandFraction(0), 0f);
        assertEquals(1f, FireBreathCurve.wallBandFraction(FireBreathCurve.FRONT_TICKS), 0f);
        assertEquals(1f, FireBreathCurve.wallBandFraction(FireBreathCurve.WALL_BAND_HOLD_END_TICKS), 0f);
        assertTrue(FireBreathCurve.WALL_BAND_HOLD_END_TICKS - FireBreathCurve.FRONT_TICKS >= 10, "held about half a second");
        assertTrue(FireBreathCurve.wallBandFraction(FireBreathCurve.WALL_BAND_HOLD_END_TICKS + 3) < 1f, "then it sinks");
        assertEquals(0f, FireBreathCurve.wallBandFraction(FireBreathCurve.WALL_LIFE_TICKS), 0f);
        assertTrue(FireBreathCurve.WALL_BAND_DISTANCE > 0.6 * 7 && FireBreathCurve.WALL_BAND_DISTANCE < 0.7 * 7,
                "the band stands at 60-70 % of the way to a target 7 blocks off");
        assertEquals(40, FireBreathCurve.WALL_FLAME_LIFE_TICKS);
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
    void theSmokeScansOnItsFirstTickAndEveryTwoTicksAfterwardsAndNeverBefore() {
        assertFalse(FireBreathCurve.smokeScans(0));
        assertFalse(FireBreathCurve.smokeScans(-5));
        assertTrue(FireBreathCurve.smokeScans(1), "the cloud acts at once");
        assertFalse(FireBreathCurve.smokeScans(2));
        assertTrue(FireBreathCurve.smokeScans(1 + FireBreathCurve.SMOKE_SCAN_TICKS));
        assertEquals(2, FireBreathCurve.SMOKE_SCAN_TICKS, "mobs must not be able to hold the caster as a target for more than a tick or two");
        int scans = 0;
        for (int age = 1; age <= FireBreathCurve.SMOKE_LIFE_TICKS; age++) {
            if (FireBreathCurve.smokeScans(age)) scans++;
            // no gap between scans may exceed the scan interval (a mob re-acquires in the gap)
            boolean someScanInAnyWindow = false;
            for (int w = age; w < age + FireBreathCurve.SMOKE_SCAN_TICKS; w++) someScanInAnyWindow |= FireBreathCurve.smokeScans(w);
            assertTrue(someScanInAnyWindow, "a scan within every " + FireBreathCurve.SMOKE_SCAN_TICKS + " ticks from age " + age);
        }
        assertEquals(15, scans, "a 30 tick cloud scans at ages 1, 3, ... 29");
    }

    @Test
    void theSmokeBlindnessIsBoundedSoOneCastCanNeverLockAPlayerOutOfTheirCooldown() {
        // Applied once per player per cast: the worst case is entering on the cloud's last scan.
        int worstCase = FireBreathCurve.SMOKE_LIFE_TICKS + FireBreathCurve.SMOKE_BLIND_TICKS;
        assertEquals(30, FireBreathCurve.SMOKE_BLIND_TICKS, "1.5 seconds");
        assertTrue(worstCase < new FireBreathingSmoke().cooldownTicks(),
                "cloud life + blindness (" + worstCase + ") must end before the variant's cooldown, or a victim is blinded permanently");
    }

    @Test
    void theConeHitsHarderTheLongerItIsHeldAndTheWallIsFixedAndTheSmokeNeverHurts() {
        assertEquals(4.0f, FireBreathCurve.coneDamage(0f), 0f, "a tap");
        assertEquals(8.0f, FireBreathCurve.coneDamage(1f), 0f, "a full charge doubles it (it also costs double chi)");
        assertEquals(6.0f, FireBreathCurve.coneDamage(0.5f), 1e-6f);
        assertEquals(4.0f, FireBreathCurve.coneDamage(-3f), 0f, "charge is clamped");
        assertEquals(8.0f, FireBreathCurve.coneDamage(9f), 0f);
        assertEquals(4.0f, FireBreathCurve.coneDamage(Float.NaN), 0f, "NaN counts as a tap");
        assertEquals(FireBreathCurve.coneDamage(0f), FireBreathCurve.damage(FireBreathMode.CONE, 0f), 0f);
        assertEquals(FireBreathCurve.coneDamage(1f), FireBreathCurve.damage(FireBreathMode.CONE, 1f), 0f);
        assertEquals(4.0f, FireBreathCurve.damage(FireBreathMode.WALL, 0f), 0f);
        assertEquals(4.0f, FireBreathCurve.damage(FireBreathMode.WALL, 1f), 0f, "the wall ignores charge");
        assertEquals(0f, FireBreathCurve.damage(FireBreathMode.SMOKE, 1f), 0f, "the smoke deals no damage");
        double previous = FireBreathCurve.coneDamage(0f);
        for (int i = 1; i <= 10; i++) {
            double now = FireBreathCurve.coneDamage(i / 10f);
            assertTrue(now > previous, "strictly stronger with charge");
            previous = now;
        }
    }

    @Test
    void aCreatureCanOnlyTakeTheOneHitOnceItsImmunityFramesAreInTheirSecondHalf() {
        assertTrue(FireBreathCurve.canLandHit(0), "a fresh creature");
        assertTrue(FireBreathCurve.canLandHit(FireBreathCurve.HALF_IFRAMES));
        assertFalse(FireBreathCurve.canLandHit(FireBreathCurve.HALF_IFRAMES + 1), "vanilla swallows the hit above 10");
        assertFalse(FireBreathCurve.canLandHit(20), "the full frames");
        assertEquals(10, FireBreathCurve.HALF_IFRAMES, "vanilla LivingEntity.hurt's threshold");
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
        assertTrue(FireBreathCurve.CONE_DAMAGE > 2.5f && FireBreathCurve.WALL_DAMAGE > 2.5f,
                "a Master ability that costs 12+ chi must out-hit the plan's 2.5 per creature");
        assertTrue(FireBreathCurve.IGNITE_SECONDS > 0);
        assertTrue(FireBreathCurve.SMOKE_LIFE_TICKS >= FireBreathCurve.WALL_LIFE_TICKS, "the cloud lasts longest: it masks a retreat");
        assertTrue(FireBreathCurve.SMOKE_RADIUS > FireBreathCurve.CONE_CHARGED_RADIUS);
        assertTrue(FireBreathCurve.SMOKE_LIFE_TICKS < 200, "below the client's 200 tick sustained lease: it never needs renewing");
    }
}
