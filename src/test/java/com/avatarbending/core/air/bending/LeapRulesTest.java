package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LeapRulesTest {
    @Test
    void aPlainJumpPeaksAtVanillasOnePointTwoFiveBlocks() {
        assertEquals(1.252, LeapRules.apex(LeapRules.JUMP_VY), 0.01);
    }

    @Test
    void theLeapRisesAboutThreeTimesAJumpAndBetweenThreeAndAHalfAndFourBlocks() {
        double apex = LeapRules.apex(LeapRules.LEAP_VY);
        double jump = LeapRules.apex(LeapRules.JUMP_VY);
        assertTrue(apex >= 3.5 && apex <= 4.0, "apex " + apex);
        assertTrue(apex / jump >= 2.7 && apex / jump <= 3.3, "ratio " + apex / jump);
    }

    @Test
    void theLeapCarriesSixToEightBlocksAcrossBeforeItLands() {
        int aloft = LeapRules.ticksAloft(LeapRules.LEAP_VY);
        double range = LeapRules.range(LeapRules.LEAP_FORWARD, aloft);
        assertTrue(aloft >= 16 && aloft <= 24, "hang time " + aloft + " ticks");
        assertTrue(range >= 6.0 && range <= 8.0, "range " + range);
    }

    @Test
    void aLeapNeedsChiAndTheCooldownAndNotAnotherLeapInFlight() {
        long never = Long.MIN_VALUE / 2;
        assertTrue(LeapRules.mayLeap(LeapRules.LEAP_CHI, false, 100, never, false));
        assertFalse(LeapRules.mayLeap(LeapRules.LEAP_CHI - 0.1f, false, 100, never, false), "not enough chi");
        assertTrue(LeapRules.mayLeap(0f, true, 100, never, false), "creative and the Avatar State leap free");
        assertFalse(LeapRules.mayLeap(50f, false, 100, 100 - LeapRules.LEAP_COOLDOWN + 1, false), "cooling down");
        assertTrue(LeapRules.mayLeap(50f, false, 100, 100 - LeapRules.LEAP_COOLDOWN, false));
        assertFalse(LeapRules.mayLeap(50f, false, 100, never, true), "already in the air");
    }

    @Test
    void theChiAndCooldownAreInLineWithWindRun() {
        assertEquals(8f, LeapRules.LEAP_CHI, "a Wind Run costs 8 chi");
        assertTrue(LeapRules.LEAP_COOLDOWN >= 10, "at least Wind Run's own cooldown");
        assertTrue(LeapRules.LEAP_COOLDOWN <= LeapRules.ticksAloft(LeapRules.LEAP_VY) + 20, "and not a long wait");
    }

    @Test
    void theFallIsCancelledInFlightAndForAFewTicksAfterTheLanding() {
        assertTrue(LeapRules.protects(110, 100, -1), "in flight");
        assertFalse(LeapRules.protects(100 + LeapRules.MAX_LEAP_TICKS + 1, 100, -1), "a leap that never lands stops protecting");
        assertTrue(LeapRules.protects(130 + LeapRules.LANDING_GRACE_TICKS, 100, 130), "the landing tick's own fall");
        assertFalse(LeapRules.protects(130 + LeapRules.LANDING_GRACE_TICKS + 1, 100, 130), "a later fall is a fall");
    }
}
