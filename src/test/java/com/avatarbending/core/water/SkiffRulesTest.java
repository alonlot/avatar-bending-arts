package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ruling B-12: the swamp skiff's bending thrust (water spec 5). */
class SkiffRulesTest {
    @Test
    void aWaterbenderOnWaterGoesFaster() {
        assertTrue(SkiffRules.boostedSpeed(0.2, true, true) > 0.2);
    }

    @Test
    void aNonBenderGetsAnOrdinaryBoat() {
        assertEquals(0.2, SkiffRules.boostedSpeed(0.2, false, true), 1e-9);
    }

    @Test
    void noBoostOnLand() {
        assertEquals(0.2, SkiffRules.boostedSpeed(0.2, true, false), 1e-9);
    }

    @Test
    void theBoostIsCapped() {
        assertEquals(SkiffRules.MAX_SPEED, SkiffRules.boostedSpeed(0.54, true, true), 1e-9);
        assertEquals(0.9, SkiffRules.boostedSpeed(0.9, true, true), 1e-9, "never slows a faster boat down");
    }

    @Test
    void aStillSkiffStaysStill() {
        assertEquals(0.0, SkiffRules.boostedSpeed(0.0, true, true), 1e-9);
    }

    @Test
    void steadyStateIsAboutAQuarterFasterThanAVanillaBoat() {
        // Vanilla boat on water: v' = 0.9 v + a (friction 0.9). With the boost: v' = (0.9 v + a) * k.
        double a = 0.04, vanilla = a / (1 - 0.9), boosted = SkiffRules.BOOST_PER_TICK * a / (1 - 0.9 * SkiffRules.BOOST_PER_TICK);
        assertTrue(boosted / vanilla > 1.15 && boosted / vanilla < 1.35, "ratio " + boosted / vanilla);
    }
}
