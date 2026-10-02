package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The charge curve of the travelling Fire Fists fireball (Plan 1D T1+FFP). */
class FireFistsCurveTest {

    private static final double EPS = 1e-9;

    @Test
    void aTapIsFastAndAFullChargeIsSixtyPercentOfThat() {
        assertEquals(2.5, FireFistsCurve.speed(0f), EPS);
        assertEquals(2.5 * 0.6, FireFistsCurve.speed(1f), EPS);
    }

    @Test
    void speedFallsMonotonicallyAsChargeRises() {
        double prev = Double.MAX_VALUE;
        for (int i = 0; i <= 10; i++) {
            float c = i / 10f;
            double s = FireFistsCurve.speed(c);
            assertTrue(s < prev, "speed must strictly fall with charge, c=" + c);
            prev = s;
        }
    }

    @Test
    void aFullChargeIsBiggerThanATap() {
        assertTrue(FireFistsCurve.hitRadius(1f) > FireFistsCurve.hitRadius(0f));
        assertTrue(FireFistsCurve.hitRadius(0f) > 0.0, "even a tap has some hit radius");
    }

    @Test
    void theDamageCurveIsTheOriginalThreeToNine() {
        assertEquals(3f, FireFistsCurve.damage(0f), EPS);
        assertEquals(9f, FireFistsCurve.damage(1f), EPS);
        assertEquals(6f, FireFistsCurve.damage(0.5f), EPS);
    }

    @Test
    void igniteSecondsAreTheOriginalThreeToSeven() {
        assertEquals(3, FireFistsCurve.igniteSeconds(0f));
        assertEquals(5, FireFistsCurve.igniteSeconds(0.5f));
        assertEquals(7, FireFistsCurve.igniteSeconds(1f));
    }

    @Test
    void blockIgnitionWidensToTheFullCubeOnlyPastHalfCharge() {
        assertEquals(0, FireFistsCurve.blockIgniteRadius(0f));
        assertEquals(0, FireFistsCurve.blockIgniteRadius(0.5f), "exactly half is still a single block (old: charge > 0.5)");
        assertEquals(1, FireFistsCurve.blockIgniteRadius(0.51f));
        assertEquals(1, FireFistsCurve.blockIgniteRadius(1f));
    }

    @Test
    void theFlightAlwaysOutlastsTheRangeAtEveryCharge() {
        for (int i = 0; i <= 20; i++) {
            float c = i / 20f;
            int life = FireFistsCurve.lifeTicks(c);
            assertTrue(life * FireFistsCurve.speed(c) >= FireFistsCurve.RANGE,
                    "the fireball must be able to fly the whole range, c=" + c + " life=" + life);
        }
    }

    @Test
    void aChargedShotTakesLongerToFlyTheRange() {
        assertTrue(FireFistsCurve.lifeTicks(1f) > FireFistsCurve.lifeTicks(0f));
    }

    @Test
    void outOfRangeAndNaNChargeIsClamped() {
        assertEquals(FireFistsCurve.speed(1f), FireFistsCurve.speed(7f), EPS);
        assertEquals(FireFistsCurve.speed(0f), FireFistsCurve.speed(-3f), EPS);
        assertEquals(FireFistsCurve.damage(0f), FireFistsCurve.damage(Float.NaN), EPS);
        assertEquals(FireFistsCurve.damage(1f), FireFistsCurve.damage(Float.POSITIVE_INFINITY), EPS);
    }

    /** m3: a tap used to fly 9 whole steps (22.5 blocks) and a full charge 13 (19.5), both past the
     *  documented range, the tap further. Simulates the construct's loop with the real curve. */
    @Test
    void aTapAndAFullChargeBothFlyExactlyTheRangeAndFizzleWithinTheirLife() {
        for (int i = 0; i <= 20; i++) {
            float c = i / 20f;
            double speed = FireFistsCurve.speed(c);
            double remaining = FireFistsCurve.RANGE;
            double travelled = 0;
            int ticks = 0;
            while (!ProjectileMath.isSpent(remaining)) {
                double step = speed * ProjectileMath.stepScale(remaining, speed);
                travelled += step;
                remaining -= step;
                ticks++;
            }
            assertEquals(FireFistsCurve.RANGE, travelled, 1e-6, "total travel at charge " + c);
            assertTrue(ticks + FireFistsCurve.LIFE_MARGIN_TICKS <= FireFistsCurve.lifeTicks(c),
                    "the life must cover the " + ticks + " flying ticks plus the fizzle tick, charge " + c
                            + " life " + FireFistsCurve.lifeTicks(c));
        }
    }
}
