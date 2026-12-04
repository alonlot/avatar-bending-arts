package com.avatarbending.core.combat.dodge;

import com.avatarbending.core.combat.dodge.DodgeRules.Refusal;
import com.avatarbending.core.combat.dodge.DoubleTapDetector.Key;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DodgeTest {

    // ---- detector ----------------------------------------------------------------------------

    @Test
    void twoPressesInsideTheWindowAreADoubleTap() {
        DoubleTapDetector d = new DoubleTapDetector();
        assertFalse(d.update(Key.LEFT, true, 10, 6));
        assertFalse(d.update(Key.LEFT, false, 11, 6));
        assertTrue(d.update(Key.LEFT, true, 14, 6));
    }

    @Test
    void theWindowIsInclusiveAndTooSlowIsNoDoubleTap() {
        DoubleTapDetector d = new DoubleTapDetector();
        d.update(Key.BACK, true, 0, 6);
        d.update(Key.BACK, false, 1, 6);
        assertTrue(d.update(Key.BACK, true, 6, 6));
        DoubleTapDetector slow = new DoubleTapDetector();
        slow.update(Key.BACK, true, 0, 6);
        slow.update(Key.BACK, false, 1, 6);
        assertFalse(slow.update(Key.BACK, true, 7, 6));
    }

    @Test
    void aHeldKeyNeverFires() {
        DoubleTapDetector d = new DoubleTapDetector();
        for (int t = 0; t < 40; t++) assertFalse(d.update(Key.RIGHT, true, t, 6));
    }

    @Test
    void aTapSpentOnADoubleTapNeedsTwoMorePresses() {
        DoubleTapDetector d = new DoubleTapDetector();
        d.update(Key.JUMP, true, 0, 6);
        d.update(Key.JUMP, false, 1, 6);
        assertTrue(d.update(Key.JUMP, true, 2, 6));
        d.update(Key.JUMP, false, 3, 6);
        assertFalse(d.update(Key.JUMP, true, 4, 6), "the third press starts a new pair");
        d.update(Key.JUMP, false, 5, 6);
        assertTrue(d.update(Key.JUMP, true, 6, 6));
    }

    @Test
    void keysAreIndependent() {
        DoubleTapDetector d = new DoubleTapDetector();
        d.update(Key.LEFT, true, 0, 6);
        d.update(Key.LEFT, false, 1, 6);
        assertFalse(d.update(Key.RIGHT, true, 2, 6));
    }

    @Test
    void theWindowIsClampedToTwoThroughTwelve() {
        assertEquals(2, DoubleTapDetector.clampWindow(-5));
        assertEquals(12, DoubleTapDetector.clampWindow(99));
        DoubleTapDetector d = new DoubleTapDetector();
        d.update(Key.LEFT, true, 0, 99);
        d.update(Key.LEFT, false, 1, 99);
        assertFalse(d.update(Key.LEFT, true, 13, 99), "99 counts as 12");
    }

    @Test
    void resetForgetsThePendingTap() {
        DoubleTapDetector d = new DoubleTapDetector();
        d.update(Key.LEFT, true, 0, 6);
        d.update(Key.LEFT, false, 1, 6);
        d.reset();
        assertFalse(d.update(Key.LEFT, true, 2, 6));
    }

    // ---- kinds -------------------------------------------------------------------------------

    @Test
    void kindsKnowTheirClipAndAirness() {
        assertEquals("dodge_sidestep_left", DodgeKind.SIDESTEP_LEFT.clip());
        assertEquals("dodge_air_leap", DodgeKind.AIR_LEAP.clip());
        assertTrue(DodgeKind.AIR_BACKFLIP.isAir());
        assertFalse(DodgeKind.BACKSTEP.isAir());
        assertEquals(DodgeKind.BACKSTEP, DodgeKind.byOrdinal(DodgeKind.BACKSTEP.ordinal()));
        assertNull(DodgeKind.byOrdinal(99));
        assertNull(DodgeKind.byOrdinal(-1));
    }

    // ---- motion ------------------------------------------------------------------------------

    @Test
    void aSidestepCoversAboutAnEighthToOneBlockInFourToSixTicks() {
        for (DodgeKind k : new DodgeKind[] {DodgeKind.SIDESTEP_LEFT, DodgeKind.SIDESTEP_RIGHT}) {
            double total = DodgeMotion.totalHorizontal(k);
            assertTrue(total >= 0.8 && total <= 1.0, "total " + total);
            assertTrue(DodgeMotion.burstTicks(k) >= 4 && DodgeMotion.burstTicks(k) <= 6);
        }
    }

    @Test
    void aSidestepFrontLoadsItsDistance() {
        double first3 = 0;
        for (int i = 0; i < 3; i++) first3 += DodgeMotion.horizontal(DodgeKind.SIDESTEP_LEFT, i);
        assertTrue(first3 >= 0.75 * DodgeMotion.totalHorizontal(DodgeKind.SIDESTEP_LEFT));
        assertEquals(0.0, DodgeMotion.horizontal(DodgeKind.SIDESTEP_LEFT, 5));
        assertEquals(0.0, DodgeMotion.horizontal(DodgeKind.SIDESTEP_LEFT, -1));
    }

    @Test
    void theBackStepIsAboutABlock() {
        double total = DodgeMotion.totalHorizontal(DodgeKind.BACKSTEP);
        assertTrue(total >= 0.8 && total <= 1.2, "total " + total);
        assertEquals(0.0, DodgeMotion.launchSpeed(DodgeKind.BACKSTEP));
        assertEquals(0, DodgeMotion.airTicks(DodgeKind.BACKSTEP));
    }

    @Test
    void theBackFlipGoesBackOneAndAHalfToTwoBlocksWithARise() {
        double total = DodgeMotion.totalHorizontal(DodgeKind.AIR_BACKFLIP);
        assertTrue(total >= 1.5 && total <= 2.0, "total " + total);
        int n = DodgeMotion.burstTicks(DodgeKind.AIR_BACKFLIP);
        assertTrue(n >= 4 && n <= 6);
        assertTrue(DodgeMotion.peakHeight(DodgeKind.AIR_BACKFLIP) >= 0.3, "rises");
    }

    @Test
    void theAirLeapRisesThreeToFiveBlocksAndHangsTwentyToThirtyTwoTicks() {
        double peak = DodgeMotion.peakHeight(DodgeKind.AIR_LEAP);
        int air = DodgeMotion.airTicks(DodgeKind.AIR_LEAP);
        assertTrue(peak >= 3.0 && peak <= 5.0, "peak " + peak);
        assertTrue(air >= 20 && air <= 32, "air ticks " + air);
        assertEquals(0.0, DodgeMotion.totalHorizontal(DodgeKind.AIR_LEAP));
    }

    @Test
    void theVerticalDisplacementsReturnToTheStartHeight() {
        double y = 0;
        int n = DodgeMotion.airTicks(DodgeKind.AIR_LEAP);
        for (int i = 0; i < n; i++) y += DodgeMotion.vertical(DodgeKind.AIR_LEAP, i);
        assertTrue(y <= 0 && y > -1.0, "end height " + y);
        assertEquals(DodgeMotion.launchSpeed(DodgeKind.AIR_LEAP), DodgeMotion.vertical(DodgeKind.AIR_LEAP, 0));
    }

    @Test
    void driveTicksCoverBurstAndFlight() {
        assertEquals(5, DodgeMotion.driveTicks(DodgeKind.SIDESTEP_LEFT));
        assertEquals(DodgeMotion.airTicks(DodgeKind.AIR_LEAP), DodgeMotion.driveTicks(DodgeKind.AIR_LEAP));
        assertTrue(DodgeMotion.driveTicks(DodgeKind.AIR_BACKFLIP) >= DodgeMotion.burstTicks(DodgeKind.AIR_BACKFLIP));
    }

    // ---- rules -------------------------------------------------------------------------------

    private static Refusal ground(DodgeKind k, boolean bender, boolean air, long now, long ready, boolean down, boolean busy) {
        return DodgeRules.check(k, bender, air, now, ready, down, busy, 0);
    }

    @Test
    void aBenderOnTheGroundMaySidestep() {
        assertEquals(Refusal.NONE, ground(DodgeKind.SIDESTEP_LEFT, true, false, 100, 0, false, false));
        assertEquals(Refusal.NONE, ground(DodgeKind.BACKSTEP, true, false, 100, 0, false, false));
    }

    @Test
    void aNonBenderMayNot() {
        assertEquals(Refusal.NOT_A_BENDER, ground(DodgeKind.SIDESTEP_LEFT, false, false, 100, 0, false, false));
    }

    @Test
    void theAirMovesNeedAnAirBender() {
        assertEquals(Refusal.NOT_AN_AIRBENDER, ground(DodgeKind.AIR_BACKFLIP, true, false, 100, 0, false, false));
        assertEquals(Refusal.NOT_AN_AIRBENDER, ground(DodgeKind.AIR_LEAP, true, false, 100, 0, false, false));
        assertEquals(Refusal.NONE, ground(DodgeKind.AIR_BACKFLIP, true, true, 100, 0, false, false));
        assertEquals(Refusal.NONE, ground(DodgeKind.AIR_LEAP, true, true, 100, 0, false, false));
    }

    @Test
    void cooldownRefusesUntilReady() {
        assertEquals(Refusal.COOLDOWN, ground(DodgeKind.SIDESTEP_LEFT, true, false, 100, 101, false, false));
        assertEquals(Refusal.NONE, ground(DodgeKind.SIDESTEP_LEFT, true, false, 101, 101, false, false));
    }

    @Test
    void aDownOrTrappedBodyAndABusyOneCannotDodge() {
        assertEquals(Refusal.INCAPACITATED, ground(DodgeKind.SIDESTEP_LEFT, true, false, 100, 0, true, false));
        assertEquals(Refusal.BUSY, ground(DodgeKind.SIDESTEP_LEFT, true, false, 100, 0, false, true));
    }

    @Test
    void groundDodgesNeedTheGroundButTheLeapHasAGraceForTheDoubleTappedJump() {
        assertEquals(Refusal.NOT_ON_GROUND, DodgeRules.check(DodgeKind.SIDESTEP_LEFT, true, true, 100, 0, false, false, 3));
        assertEquals(Refusal.NONE, DodgeRules.check(DodgeKind.SIDESTEP_LEFT, true, true, 100, 0, false, false, 2));
        assertEquals(Refusal.NONE, DodgeRules.check(DodgeKind.AIR_LEAP, true, true, 100, 0, false, false, 8));
        assertEquals(Refusal.NOT_ON_GROUND, DodgeRules.check(DodgeKind.AIR_LEAP, true, true, 100, 0, false, false, 9));
        assertEquals(Refusal.NOT_ON_GROUND, DodgeRules.check(DodgeKind.AIR_BACKFLIP, true, true, 100, 0, false, false, 5));
    }

    @Test
    void cooldownsFollowTheBrief() {
        assertEquals(12, DodgeRules.cooldown(DodgeKind.SIDESTEP_LEFT));
        assertEquals(12, DodgeRules.cooldown(DodgeKind.SIDESTEP_RIGHT));
        assertEquals(30, DodgeRules.cooldown(DodgeKind.AIR_LEAP));
        assertTrue(DodgeRules.cooldown(DodgeKind.AIR_BACKFLIP) > DodgeRules.cooldown(DodgeKind.BACKSTEP));
        assertEquals(100, DodgeRules.AUTO_COOLDOWN);
    }

    @Test
    void theAutomaticSidestepHasItsOwnCooldownAndNeedsTheGround() {
        assertEquals(Refusal.NONE, DodgeRules.checkAuto(500, 0, false, false, 0));
        assertEquals(Refusal.COOLDOWN, DodgeRules.checkAuto(500, 501, false, false, 0));
        assertEquals(Refusal.INCAPACITATED, DodgeRules.checkAuto(500, 0, true, false, 0));
        assertEquals(Refusal.BUSY, DodgeRules.checkAuto(500, 0, false, true, 0));
        assertEquals(Refusal.NOT_ON_GROUND, DodgeRules.checkAuto(500, 0, false, false, 4));
    }
}
