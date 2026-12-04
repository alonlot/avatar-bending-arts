package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthFistsRulesTest {
    @Test
    void aTapIsAKickOnlyWhenTheLookIsMoreThanTwentyDegreesBelowTheHorizon() {
        assertFalse(EarthFistsRules.isKick(0f), "a level look is the punch");
        assertFalse(EarthFistsRules.isKick(3f), "the showcase's near-level look is the punch");
        assertFalse(EarthFistsRules.isKick(-40f), "looking up is the punch");
        assertFalse(EarthFistsRules.isKick(20f), "exactly 20 degrees is still the punch");
        assertTrue(EarthFistsRules.isKick(20.5f));
        assertTrue(EarthFistsRules.isKick(45f));
        assertTrue(EarthFistsRules.isKick(90f));
        assertFalse(EarthFistsRules.isKick(Float.NaN), "NaN never kicks");
    }

    @Test
    void aKickedRockFliesAtShinToKneeHeight() {
        assertTrue(EarthFistsRules.KICK_FLIGHT_HEIGHT >= 0.4 && EarthFistsRules.KICK_FLIGHT_HEIGHT <= 0.6);
    }

    @Test
    void theDustWallIsAboutOnePointTwoHighAndThreeWide() {
        assertEquals(1.2, EarthFistsRules.WALL_HEIGHT, 1e-9);
        assertEquals(3.0, EarthFistsRules.WALL_WIDTH, 1e-9);
        // wall at the origin travelling +Z
        assertTrue(EarthFistsRules.wallCovers(0, 0, 0, 0, 1, 0, 0.5, 0), "its middle, knee high");
        assertTrue(EarthFistsRules.wallCovers(0, 0, 0, 0, 1, 1.4, 1.1, 0.3), "out at the side, still inside 1.5");
        assertFalse(EarthFistsRules.wallCovers(0, 0, 0, 0, 1, 1.6, 0.5, 0), "wider than 3 blocks");
        assertFalse(EarthFistsRules.wallCovers(0, 0, 0, 0, 1, 0, 1.3, 0), "taller than 1.2 blocks");
        assertFalse(EarthFistsRules.wallCovers(0, 0, 0, 0, 1, 0, -0.1, 0), "below the floor it stands on");
        assertFalse(EarthFistsRules.wallCovers(0, 0, 0, 0, 1, 0, 0.5, 1.0), "ahead of the wall's depth");
        // the wall's frame turns with the throw line (+X)
        assertTrue(EarthFistsRules.wallCovers(0, 0, 0, 1, 0, 0.2, 0.5, 1.4));
        assertFalse(EarthFistsRules.wallCovers(0, 0, 0, 1, 0, 1.4, 0.5, 0.2));
    }
}
