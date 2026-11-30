package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RockGlovesRulesTest {

    @Test
    void lookingUpClimbsLookingDownDescendsLevelHolds() {
        assertEquals(RockGlovesRules.CLIMB_SPEED, RockGlovesRules.climbSpeed(-40f));
        assertEquals(-RockGlovesRules.CLIMB_SPEED, RockGlovesRules.climbSpeed(60f));
        assertEquals(0.0, RockGlovesRules.climbSpeed(3f));
        assertEquals(0.0, RockGlovesRules.climbSpeed(Float.NaN));
    }

    @Test
    void onlyAFreshSneakLetsGo() {
        assertTrue(RockGlovesRules.letGo(true, false));
        assertFalse(RockGlovesRules.letGo(true, true), "the sneak held to cast magnetization must not drop the bender");
        assertFalse(RockGlovesRules.letGo(false, true));
    }

    @Test
    void rockShoesClingToWallsAndHangFromCeilingsOnlyWhenAirborne() {
        assertEquals(EarthGrip.WALL, RockGlovesRules.shoesGrip(false, true, false, false));
        assertEquals(EarthGrip.CEILING, RockGlovesRules.shoesGrip(false, true, true, false));
        assertEquals(EarthGrip.NONE, RockGlovesRules.shoesGrip(true, true, true, false), "standing: no grip");
        assertEquals(EarthGrip.NONE, RockGlovesRules.shoesGrip(false, true, false, true), "let go");
        assertEquals(EarthGrip.NONE, RockGlovesRules.shoesGrip(false, false, false, false));
    }

    @Test
    void magnetizationWalksWallsFromTheGroundOnlyWhenClimbing() {
        assertEquals(EarthGrip.WALL, RockGlovesRules.magnetGrip(true, true, false, -40f, false));
        assertEquals(EarthGrip.NONE, RockGlovesRules.magnetGrip(true, true, false, 0f, false));
        assertEquals(EarthGrip.WALL, RockGlovesRules.magnetGrip(false, true, false, 0f, false));
        assertEquals(EarthGrip.CEILING, RockGlovesRules.magnetGrip(false, true, true, -40f, false), "upside down wins");
        assertEquals(EarthGrip.NONE, RockGlovesRules.magnetGrip(false, true, true, -40f, true));
    }

    @Test
    void walkingOffTheTopOfAWallMantles() {
        assertTrue(RockGlovesRules.mantle(EarthGrip.WALL, EarthGrip.NONE, false, false));
        assertFalse(RockGlovesRules.mantle(EarthGrip.WALL, EarthGrip.NONE, false, true), "a let-go drops");
        assertFalse(RockGlovesRules.mantle(EarthGrip.WALL, EarthGrip.CEILING, false, false));
        assertFalse(RockGlovesRules.mantle(EarthGrip.NONE, EarthGrip.NONE, false, false));
    }

    @Test
    void handsComeFromTheirOwnSideBesideTheFeet() {
        double ideal = RockGlovesRules.handCost(1.0, 0.5, +1);
        assertEquals(0.0, ideal, 1e-9);
        assertTrue(RockGlovesRules.handCost(1.0, 1.5, +1) > ideal);
        assertEquals(Double.POSITIVE_INFINITY, RockGlovesRules.handCost(-1.0, 0.5, +1), "right-side block for the left hand");
        assertEquals(Double.POSITIVE_INFINITY, RockGlovesRules.handCost(0.0, 1.0, -1), "straight ahead is neither side");
        assertEquals(Double.POSITIVE_INFINITY, RockGlovesRules.handCost(-1.0, -2.0, -1), "behind the bender");
        assertEquals(0.0, RockGlovesRules.handCost(-1.0, 0.5, -1), 1e-9);
    }
}
