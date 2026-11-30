package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirPassiveRulesTest {

    @Test
    void theDodgeWindowGrowsTheLongerAFightRuns() {
        assertEquals(AgilityModel.DODGE_BASE, AgilityModel.dodgeChance(0), 1e-6f);
        assertTrue(AgilityModel.dodgeChance(20) > AgilityModel.dodgeChance(5), "line 99: grows, rather than shrinking");
        assertEquals(AgilityModel.DODGE_MAX, AgilityModel.dodgeChance(10_000), 1e-6f);
        assertEquals(AgilityModel.DODGE_BASE, AgilityModel.dodgeChance(-7), 1e-6f);
    }

    @Test
    void aFightLastsUntilTenQuietSeconds() {
        long start = AgilityModel.nextCombatStart(-1, Long.MIN_VALUE / 4, 1000);
        assertEquals(1000, start, "the first blow starts a fight");
        assertEquals(1000, AgilityModel.nextCombatStart(start, 1100, 1200), "blows 5 s apart continue it");
        assertEquals(5, AgilityModel.fightSeconds(1000, 1100, 1100));
        assertEquals(0, AgilityModel.fightSeconds(1000, 1100, 1100 + AgilityModel.COMBAT_TIMEOUT_TICKS + 1),
                "ten quiet seconds end the fight");
        assertEquals(5000, AgilityModel.nextCombatStart(1000, 1100, 5000), "a new fight starts fresh");
    }

    @Test
    void reedInTheWindEscalatesAndCaps() {
        assertEquals(ReedInTheWind.BASE, ReedInTheWind.whiffChance(0), 1e-6f);
        assertTrue(ReedInTheWind.whiffChance(2) > ReedInTheWind.whiffChance(1));
        assertEquals(ReedInTheWind.MAX, ReedInTheWind.whiffChance(50), 1e-6f);
        assertTrue(ReedInTheWind.MAX < 1f, "never a perfect wall");
    }

    @Test
    void reedOnlyWhileNotAttacking() {
        assertFalse(ReedInTheWind.isPassive(1000, 1000 + ReedInTheWind.PASSIVE_AFTER_TICKS - 1));
        assertTrue(ReedInTheWind.isPassive(1000, 1000 + ReedInTheWind.PASSIVE_AFTER_TICKS));
    }

    @Test
    void evasionPrefersReedForPassiveMeleeThenDodge() {
        assertEquals(Evasion.Outcome.WHIFF, Evasion.decide(true, true, 0, 0, 0.1f, 0.99f));
        assertEquals(Evasion.Outcome.HIT, Evasion.decide(true, true, 0, 0, 0.3f, 0.99f));
        assertEquals(Evasion.Outcome.DODGE, Evasion.decide(true, false, 0, 0, 0.0f, 0.01f),
                "an attacking airbender gets no reed, but can still dodge");
        assertEquals(Evasion.Outcome.HIT, Evasion.decide(false, true, 9, 0, 0.0f, 0.99f),
                "reed is melee only: projectiles are not swings");
        assertEquals(Evasion.Outcome.HIT, Evasion.decide(true, true, 0, 0, Float.NaN, Float.NaN),
                "a garbage roll never evades");
    }

    @Test
    void theCushionOnlyCatchesLandingsThatWouldHurt() {
        assertTrue(AirCushion.wouldHurt(10f, 1f, 0), "a 10-block drop hurts");
        assertFalse(AirCushion.wouldHurt(10f, 0f, 0), "multiplier 0 (a bed, sweet berries...) never hurts");
        assertFalse(AirCushion.wouldHurt(3f, 1f, 0), "3 blocks deals ceil(0) = 0");
        assertTrue(AirCushion.wouldHurt(3.1f, 1f, 0), "just over 3 blocks rounds up to 1");
        assertFalse(AirCushion.wouldHurt(5f, 1f, 2), "Jump Boost II absorbs two more blocks");
        assertTrue(AirCushion.wouldHurt(10f, 0.2f, 0), "a hay bale (0.2) still hurts a 10-block fall: ceil(1.4) = 2");
        assertFalse(AirCushion.wouldHurt(Float.NaN, 1f, 0));
        assertFalse(AirCushion.wouldHurt(10f, Float.NaN, 0));
    }

    @Test
    void theCushionIgnoresHops() {
        assertFalse(AirCushion.worthCatching(1.5f));
        assertTrue(AirCushion.worthCatching(AirCushion.CATCH_MIN_FALL));
    }
}
