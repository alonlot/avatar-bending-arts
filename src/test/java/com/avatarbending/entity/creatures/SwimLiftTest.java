package com.avatarbending.entity.creatures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The polar bear dog's swimming buoyancy: it rises when deep, settles at its float depth. */
class SwimLiftTest {
    @Test
    void noLiftAtOrAboveTheFloatDepth() {
        assertEquals(0.0, SwimLift.lift(0.0));
        assertEquals(0.0, SwimLift.lift(SwimLift.FLOAT_DEPTH));
    }

    @Test
    void liftGrowsWithDepthAndIsCapped() {
        assertTrue(SwimLift.lift(1.2) > SwimLift.lift(1.0));
        assertTrue(SwimLift.lift(1.0) > 0.0);
        assertEquals(0.08, SwimLift.lift(5.0), 1e-9);
    }

    @Test
    void aSinkingBearIsPushedBackUpAndSettlesNearTheFloatDepth() {
        // a simple column: the bear's feet depth follows its vertical speed; gravity in water pulls 0.02 per tick
        double depth = 2.5, vy = 0.0;
        for (int i = 0; i < 400; i++) {
            vy = SwimLift.verticalSpeed(vy - 0.02, depth);
            depth -= vy;
        }
        assertEquals(SwimLift.FLOAT_DEPTH, depth, 0.25);
    }

    @Test
    void aRiddenEelHoundIsLiftedWhenUnderTheSurfaceUnlessTheRiderDescends() {
        assertEquals(0.0, SwimLift.eelLift(SwimLift.EEL_FLOAT_DEPTH, false));
        assertEquals(0.0, SwimLift.eelLift(0.1, false));
        assertTrue(SwimLift.eelLift(2.0, false) > 0.0);
        assertTrue(SwimLift.eelLift(2.0, false) > SwimLift.eelLift(1.0, false));
        assertEquals(SwimLift.EEL_MAX_LIFT, SwimLift.eelLift(9.0, false), 1e-9);
        assertTrue(SwimLift.eelVerticalSpeed(-0.7, 2.0, false) > -0.7, "a splashed-down hound is turned upward");
        assertTrue(SwimLift.eelVerticalSpeed(-0.7, 2.0, false) < 0.0, "but not instantly");
        assertEquals(0.0, SwimLift.eelLift(2.0, true), "holding descend dives");
        assertEquals(-0.3, SwimLift.eelVerticalSpeed(-0.3, 2.0, true), 1e-9);
    }

    @Test
    void aSunkEelHoundRisesToTheFloatDepthAndStaysThere() {
        double depth = 2.5, vy = -0.3; // dived in after a leap, still sinking
        for (int i = 0; i < 200; i++) {
            vy = SwimLift.eelVerticalSpeed(vy * 0.8, depth, false);
            depth -= vy;
            depth = Math.max(depth, 0.0);
        }
        assertEquals(SwimLift.EEL_FLOAT_DEPTH, depth, 0.25);
    }

    @Test
    void aSurfacedEelHoundIsNotPushedFurther() {
        assertEquals(0.01, SwimLift.eelVerticalSpeed(0.01, 0.4, false), 1e-9);
        assertEquals(-0.05, SwimLift.eelVerticalSpeed(-0.05, 0.6, false), 1e-9);
    }
}
