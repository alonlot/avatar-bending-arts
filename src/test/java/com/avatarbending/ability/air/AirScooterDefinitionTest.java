package com.avatarbending.ability.air;

import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.air.bending.HoverMath;
import com.avatarbending.primitive.TargetingMath.Vec;
import com.avatarbending.entity.air.AirScooterConstruct.Mode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 19: Air Scooter (spec ability 11) - the family, which ball a cast rides, and the ball's steering. */
class AirScooterDefinitionTest {
    @Test
    void airScooterIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(AirScooter.ID, AirScooter.PASSENGER, AirScooter.WHEEL);
    }

    @Test
    void theBracketTechniqueIsAdeptAndNeverAnAttack() {
        for (String id : new String[] {AirScooter.ID, AirScooter.PASSENGER, AirScooter.WHEEL}) {
            assertEquals(MasteryTier.ADEPT, AirTuning.of(id).tier(), id + " (R-BRACKET-TIER)");
            assertFalse(AirTuning.offensive(id), id + " keeps the bender passive");
        }
    }

    @Test
    void onlyAHeldStillCastLevitates() {
        assertEquals(Mode.HOVER, AirScooter.mode(false, false, 1f, 0.0), "held, standing still");
        assertEquals(Mode.HOVER, AirScooter.mode(false, false, AirScooter.HOVER_AT, 0.0), "from the threshold");
        assertEquals(Mode.RIDE, AirScooter.mode(false, false, Math.nextDown(AirScooter.HOVER_AT), 0.0), "short of it");
        assertEquals(Mode.RIDE, AirScooter.mode(false, false, 1f, 0.3), "held while moving: a ride");
        assertEquals(Mode.RIDE, AirScooter.mode(false, true, 1f, 0.0), "a passenger always rides");
        assertEquals(Mode.WHEEL, AirScooter.mode(true, false, 1f, 0.0), "the wheel is the wheel");
    }

    @Test
    void theLevitationLastsFiveToTenSeconds() {
        assertEquals(100, AirScooter.ticks(Mode.HOVER, AirScooter.HOVER_AT), "5 s (spec)");
        assertEquals(200, AirScooter.ticks(Mode.HOVER, 1f), "10 s (spec)");
        assertTrue(AirScooter.ticks(Mode.RIDE, 0f) >= 200 && AirScooter.ticks(Mode.RIDE, 1f) > AirScooter.ticks(Mode.RIDE, 0f));
    }

    @Test
    void theBallGoesWhereTheRiderSteers() {
        Vec ahead = HoverMath.steer(0f, 1f, 0f, 0.6);
        assertEquals(0.6, ahead.z(), 1e-9, "yaw 0 forward is +Z");
        assertEquals(0.0, ahead.x(), 1e-9);
        Vec west = HoverMath.steer(0f, 1f, 90f, 0.6);
        assertEquals(-0.6, west.x(), 1e-9, "yaw 90 forward is -X");
        Vec diagonal = HoverMath.steer(1f, 1f, 0f, 0.6);
        assertEquals(0.6, diagonal.length(), 1e-9, "never faster on a diagonal");
        assertTrue(diagonal.x() > 0, "strafe left is +X at yaw 0");
        assertEquals(Vec.ZERO, HoverMath.steer(0f, 0f, 37f, 0.6), "no keys, no drive");
        assertEquals(Vec.ZERO, HoverMath.steer(Float.NaN, Float.NaN, 0f, 0.6));
    }

    @Test
    void theHeldBallClimbsToItsHeightAndHolds() {
        assertTrue(HoverMath.ballSpeed(0.0, 0.9) > 0, "rising");
        assertTrue(HoverMath.ballSpeed(2.0, 0.9) < 0, "sinking back");
        assertEquals(0.0, HoverMath.ballSpeed(0.9, 0.9), 1e-9, "holding");
        assertTrue(HoverMath.ballSpeed(-50, 0.9) <= 0.2, "a capped climb");
        assertEquals(0.0, HoverMath.ballSpeed(Double.NaN, 1), 1e-9);
    }
}
