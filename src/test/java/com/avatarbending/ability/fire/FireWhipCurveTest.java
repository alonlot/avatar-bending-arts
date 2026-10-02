package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fire Whip's numbers: reach by charge, the unfurl, the pull window. */
class FireWhipCurveTest {

    @Test
    void aTapReachesTheBaseAndAFullChargeTheChargedReach() {
        assertEquals(FireWhipCurve.BASE_REACH, FireWhipCurve.reach(0f), 1e-12);
        assertEquals(FireWhipCurve.CHARGED_REACH, FireWhipCurve.reach(1f), 1e-12);
        assertEquals(6.0, FireWhipCurve.reach(0f), 1e-12, "the plan's tap reach");
        assertEquals(12.0, FireWhipCurve.reach(1f), 1e-12, "the plan's charged reach");
    }

    @Test
    void holdingLongerReachesFurtherAndNeverBeyondTheEnds() {
        double previous = FireWhipCurve.reach(0f);
        for (int i = 1; i <= 10; i++) {
            double now = FireWhipCurve.reach(i / 10f);
            assertTrue(now > previous, "charge " + i / 10f + " must reach further than the one before");
            previous = now;
        }
        assertEquals(9.0, FireWhipCurve.reach(0.5f), 1e-9, "half charge is half way");
        assertEquals(FireWhipCurve.BASE_REACH, FireWhipCurve.reach(-3f), 1e-12, "below 0 clamps to a tap");
        assertEquals(FireWhipCurve.CHARGED_REACH, FireWhipCurve.reach(7f), 1e-12, "above 1 clamps to full");
        assertEquals(FireWhipCurve.BASE_REACH, FireWhipCurve.reach(Float.NaN), 1e-12, "NaN counts as a tap");
    }

    @Test
    void theLashUnfurlsOverExactlyItsExtendTicksAndStaysFull() {
        assertEquals(0.0, FireWhipCurve.extendFraction(0), 0.0);
        assertEquals(0.0, FireWhipCurve.extendFraction(-4), 0.0);
        double previous = 0.0;
        for (int age = 1; age < FireWhipCurve.EXTEND_TICKS; age++) {
            double f = FireWhipCurve.extendFraction(age);
            assertTrue(f > previous && f < 1.0, "age " + age + " is part-way: " + f);
            previous = f;
        }
        assertEquals(1.0, FireWhipCurve.extendFraction(FireWhipCurve.EXTEND_TICKS), 0.0);
        assertEquals(1.0, FireWhipCurve.extendFraction(FireWhipCurve.LASH_TICKS + 50), 0.0);
    }

    @Test
    void theConstructLivesLongEnoughToPullOnlyWhenItPulls() {
        assertEquals(FireWhipCurve.LASH_TICKS, FireWhipCurve.lifeTicks(false));
        assertEquals(FireWhipCurve.LASH_TICKS + FireWhipCurve.PULL_TICKS, FireWhipCurve.lifeTicks(true));
        assertEquals(FireWhipCurve.EXTEND_TICKS + FireWhipCurve.HOLD_TICKS, FireWhipCurve.LASH_TICKS);
    }

    @Test
    void theTetherSnapsBeyondTheLashesReachPlusTheMargin() {
        assertEquals(FireWhipCurve.CHARGED_REACH + FireWhipCurve.TETHER_MARGIN,
                FireWhipCurve.maxTether(FireWhipCurve.CHARGED_REACH), 1e-12);
        // A creature struck at the very tip of a full-charge lash must still be inside the tether.
        assertTrue(FireWhipCurve.stillPulling(FireWhipCurve.CHARGED_REACH + 0.5,
                FireWhipCurve.maxTether(FireWhipCurve.CHARGED_REACH)));
    }

    @Test
    void aGrabbedCreatureIsPulledOnlyBetweenArmsReachAndTheTether() {
        double max = FireWhipCurve.maxTether(FireWhipCurve.BASE_REACH);
        assertFalse(FireWhipCurve.stillPulling(FireWhipCurve.PULL_SLACK, max), "arrived: let go");
        assertFalse(FireWhipCurve.stillPulling(0.5, max), "already in the caster's face");
        assertTrue(FireWhipCurve.stillPulling(FireWhipCurve.PULL_SLACK + 0.01, max));
        assertTrue(FireWhipCurve.stillPulling(max, max), "exactly at the limit still holds");
        assertFalse(FireWhipCurve.stillPulling(max + 0.01, max), "the tether has snapped");
        assertFalse(FireWhipCurve.stillPulling(Double.NaN, max), "NaN never pulls");
    }

    @Test
    void theBarrageIsAFanOfFiveShorterNonPullingLashes() {
        assertEquals(5, FireWhipCurve.BARRAGE_LASHES);
        assertEquals(18.0, FireWhipCurve.BARRAGE_STEP_DEGREES, 0.0);
        assertEquals(8.0, FireWhipCurve.BARRAGE_REACH, 0.0);
        assertTrue(FireWhipCurve.BARRAGE_REACH > FireWhipCurve.BASE_REACH
                && FireWhipCurve.BARRAGE_REACH < FireWhipCurve.CHARGED_REACH);
    }

    @Test
    void aTautLashBulgesLessThanAStrikingOne() {
        assertTrue(FireWhipCurve.liftFraction(true) < FireWhipCurve.liftFraction(false));
        assertTrue(FireWhipCurve.liftFraction(true) > 0.0);
    }
}
