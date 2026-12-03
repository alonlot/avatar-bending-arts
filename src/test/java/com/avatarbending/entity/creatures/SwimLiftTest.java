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
}
