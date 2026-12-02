package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class QuicksandMathTest {
    @Test
    void sinksToTheWaistWithinTwoSeconds() {
        assertTrue(QuicksandMath.sinkBlocksIn(40) >= 0.9, "sunk " + QuicksandMath.sinkBlocksIn(40));
    }

    @Test
    void stillCrawlsSidewaysSoItCannotBeWadedOut() {
        assertTrue(QuicksandMath.STUCK_XZ <= 0.35);
        assertTrue(QuicksandMath.STUCK_Y > QuicksandMath.STUCK_XZ, "it sinks faster than it lets you wade");
    }

    @Test
    void theThrowClearsAOneBlockPoolAndLandsBeyondIt() {
        assertTrue(QuicksandMath.peakHeight(QuicksandMath.LIFT_UP) > 1.2);
        // thrown from the pool floor, landing on ground one block above it, past a 3x3 pool's half width
        assertTrue(QuicksandMath.reach(QuicksandMath.LIFT_UP, QuicksandMath.LIFT_PUSH, 1.0) > 2.0,
                "reach " + QuicksandMath.reach(QuicksandMath.LIFT_UP, QuicksandMath.LIFT_PUSH, 1.0));
    }

    @Test
    void liftFollowsTheLookAndSurvivesGarbage() {
        double[] v = QuicksandMath.liftVelocity(0, 5);
        assertEquals(0.0, v[0], 1e-9);
        assertEquals(QuicksandMath.LIFT_PUSH, v[2], 1e-9);
        assertEquals(QuicksandMath.LIFT_UP, v[1], 1e-9);
        assertEquals(0.0, QuicksandMath.liftVelocity(0, 0)[2]);
        assertEquals(0.0, QuicksandMath.liftVelocity(Double.NaN, 1)[0]);
    }

    @Test
    void freeWindowOutlastsTheLift() {
        assertTrue(QuicksandMath.FREE_TICKS > QuicksandMath.LIFT_DELAY_TICKS + 20);
        assertTrue(QuicksandMath.LIFT_DELAY_TICKS <= 10, "out of the pool within about a second");
    }
}
