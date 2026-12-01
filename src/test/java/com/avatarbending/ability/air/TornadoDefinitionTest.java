package com.avatarbending.ability.air;

import com.avatarbending.entity.air.AirVortexConstruct;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 21: Tornado (spec ability 13) - the family, the hold split and the merge scale. */
class TornadoDefinitionTest {

    @Test
    void tornadoIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(Tornado.ID, Tornado.RIDE, Tornado.MERGE);
    }

    @Test
    void mergingGrowsTheTornadoUpToACap() {
        assertEquals(1f, Tornado.mergeScale(0));
        assertEquals(2f, Tornado.mergeScale(2));
        assertTrue(Tornado.mergeScale(10) <= Tornado.MAX_MERGE_SCALE);
        assertEquals(1f, Tornado.mergeScale(-3), "no negative merges");
        assertTrue(Tornado.TAP_RADIUS * Tornado.MAX_MERGE_SCALE <= AirVortexConstruct.MAX_RADIUS, "never clamped away");
    }

    @Test
    void onlyARealHoldIsTheStaticVortex() {
        assertFalse(Tornado.isVortex(0f));
        assertFalse(Tornado.isVortex(Math.nextDown(Tornado.VORTEX_AT)));
        assertTrue(Tornado.isVortex(Tornado.VORTEX_AT));
    }

    @Test
    void theKickIsThrownFromTheTopOfAHop() {
        int strike = new AirTechnique(AirTuning.of(Tornado.ID), c -> { }).strikeTicks();
        assertTrue(strike > Tornado.HOP_LEAD, "the hop starts after the release begins: strike " + strike);
        // A vanilla hop at HOP_SPEED tops out after ~6 ticks (gravity 0.08, drag 0.98).
        double v = Tornado.HOP_SPEED;
        int apex = 0;
        while (v > 0) { v = (v - 0.08) * 0.98; apex++; }
        assertTrue(Math.abs(apex - Tornado.HOP_LEAD) <= 1, "the kick lands at the top of the hop, apex " + apex);
    }

    @Test
    void theRideOutrunsWalkingAndClimbs() {
        assertTrue(Tornado.RIDE_SPEED > 0.3, "high-speed travel");
        assertTrue(Tornado.CLIMB_SPEED > 0.3, "ascends near-vertical drops");
    }

    // Red if: Tornado.rideVy ignores RIDE_HEIGHT (the rider is not held above the ground).
    @org.junit.jupiter.api.Test
    void theRideHoldsTheRiderAboveTheGroundSmoothly() {
        assertTrue(Tornado.RIDE_HEIGHT >= 2.0 && Tornado.RIDE_HEIGHT <= 2.5);
        assertTrue(Tornado.rideVy(10, 10, false) > 0 && Tornado.rideVy(10, 10, false) <= 0.3 + 1e-9, "rises from the ground, capped");
        assertEquals(0.0, Tornado.rideVy(10 + Tornado.RIDE_HEIGHT, 10, false), 1e-9);
        assertTrue(Tornado.rideVy(10 + 5, 10, false) < 0, "sinks back to the ride height");
        assertTrue(Tornado.rideVy(12, 10, false) < Tornado.rideVy(11, 10, false), "eases off as it nears the height");
        assertEquals(Tornado.CLIMB_SPEED, Tornado.rideVy(12, 10, true), 0.0);
    }
}
