package com.avatarbending.core.creatures;

import com.avatarbending.core.creatures.ArmadilloLionRules.Phase;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Creatures spec 3.8 (armadillo lion) and 3.11 (cat owl), as pure rules. */
class WildCreatureRulesTest {
    // ------------------------------------------------------------------ armadillo lion

    @Test
    void theLionHuntsByDayOnly() {
        assertTrue(ArmadilloLionRules.isHuntingHour(1000));
        assertTrue(ArmadilloLionRules.isHuntingHour(6000 + 24000 * 3));
        assertFalse(ArmadilloLionRules.isHuntingHour(14000));
        assertFalse(ArmadilloLionRules.isHuntingHour(18000));
    }

    @Test
    void aCrouchingPlayerBeyondSixBlocksIsNotStalked() {
        assertTrue(ArmadilloLionRules.mayStalkPlayer(10, false, false));
        assertFalse(ArmadilloLionRules.mayStalkPlayer(10, true, false));
        assertTrue(ArmadilloLionRules.mayStalkPlayer(5.5, true, false));
        assertFalse(ArmadilloLionRules.mayStalkPlayer(16.5, false, false));
        assertFalse(ArmadilloLionRules.mayStalkPlayer(3, false, true), "creative and spectators are ignored");
    }

    @Test
    void livestockIsStalkedWithinSixteenBlocks() {
        assertTrue(ArmadilloLionRules.mayStalkLivestock(16));
        assertFalse(ArmadilloLionRules.mayStalkLivestock(16.1));
    }

    @Test
    void aTargetThatSneaksAwayIsLostButLivestockIsChasedToTheGiveUpRange() {
        assertTrue(ArmadilloLionRules.keepsTarget(20, false, false, false));
        assertFalse(ArmadilloLionRules.keepsTarget(25, false, false, false));
        assertTrue(ArmadilloLionRules.keepsTarget(20, true, false, false));
        assertFalse(ArmadilloLionRules.keepsTarget(8, true, true, false));
    }

    @Test
    void itRollsOnlyFromTheRollingBandWhenReadyAndInSight() {
        assertTrue(ArmadilloLionRules.startsRoll(8, true, true));
        assertFalse(ArmadilloLionRules.startsRoll(2, true, true), "too close: it bites");
        assertFalse(ArmadilloLionRules.startsRoll(13, true, true), "too far: it creeps nearer");
        assertFalse(ArmadilloLionRules.startsRoll(8, false, true), "cooling down");
        assertFalse(ArmadilloLionRules.startsRoll(8, true, false), "no line of sight");
    }

    @Test
    void theAttackRunsRoarCurlRollUncurlThenStalksAgain() {
        Phase p = Phase.ROAR;
        int t = 0;
        int guard = 0;
        StringBuilder seen = new StringBuilder();
        while (p != Phase.STALK && guard++ < 500) {
            t++;
            boolean hit = p == Phase.ROLL && t == 20;
            Phase n = ArmadilloLionRules.next(p, t, true, hit, false);
            if (n != p) {
                seen.append(n).append(' ');
                t = 0;
            }
            p = n;
        }
        assertEquals("CURL ROLL UNCURL STALK ", seen.toString());
    }

    @Test
    void theRollEndsOnAWallOrAfterItsTime() {
        assertEquals(Phase.UNCURL, ArmadilloLionRules.next(Phase.ROLL, 5, true, false, true));
        assertEquals(Phase.UNCURL, ArmadilloLionRules.next(Phase.ROLL, ArmadilloLionRules.ROLL_MAX_TICKS, true, false, false));
        assertEquals(Phase.ROLL, ArmadilloLionRules.next(Phase.ROLL, 5, true, false, false));
        assertTrue(Phase.ROLL.curled());
        assertFalse(Phase.CURL.curled());
    }

    @Test
    void curledArmorIsTwenty() {
        assertEquals(20.0, ArmadilloLionRules.BASE_ARMOR + ArmadilloLionRules.CURLED_ARMOR_BONUS);
    }

    // ------------------------------------------------------------------ cat owl

    @Test
    void nightIsDuskToFirstLight() {
        assertFalse(CatOwlRules.isNight(6000));
        assertFalse(CatOwlRules.isNight(12999));
        assertTrue(CatOwlRules.isNight(13000));
        assertTrue(CatOwlRules.isNight(18000 + 24000));
        assertFalse(CatOwlRules.isNight(23000));
    }

    @Test
    void itSleepsByDayOnAPerchAtOnceOnTheGroundOnlyAfterSearching() {
        assertTrue(CatOwlRules.shouldSleep(false, true, true, 0, 0));
        assertFalse(CatOwlRules.shouldSleep(false, true, false, 0, 10));
        assertTrue(CatOwlRules.shouldSleep(false, true, false, 0, CatOwlRules.GROUND_SLEEP_TICKS));
        assertFalse(CatOwlRules.shouldSleep(true, true, true, 0, 0), "awake at night");
        assertFalse(CatOwlRules.shouldSleep(false, false, true, 0, 0), "not in flight");
        assertFalse(CatOwlRules.shouldSleep(false, true, true, 5, 0), "not while startled");
    }

    @Test
    void itHuntsAtNightOnly() {
        assertTrue(CatOwlRules.mayHunt(true, false, 0));
        assertFalse(CatOwlRules.mayHunt(false, false, 0));
        assertFalse(CatOwlRules.mayHunt(true, true, 0));
        assertFalse(CatOwlRules.mayHunt(true, false, 10));
    }
}
