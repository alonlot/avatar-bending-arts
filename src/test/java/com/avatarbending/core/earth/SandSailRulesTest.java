package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SandSailRulesTest {
    @Test
    void cruiseIsEightBlocksASecond() {
        assertEquals(8.0, SandSailRules.CRUISE * 20, 1e-9);
    }

    @Test
    void speedRampsUpOverHalfASecondAndNeverOvershoots() {
        assertEquals(0.0, SandSailRules.rampSpeed(0), 1e-9);
        double last = 0;
        for (int t = 1; t <= SandSailRules.RAMP_TICKS; t++) {
            double v = SandSailRules.rampSpeed(t);
            assertTrue(v > last, "monotonic at " + t);
            assertTrue(v <= SandSailRules.CRUISE + 1e-9);
            last = v;
        }
        assertEquals(SandSailRules.CRUISE, SandSailRules.rampSpeed(SandSailRules.RAMP_TICKS), 1e-9);
        assertEquals(SandSailRules.CRUISE, SandSailRules.rampSpeed(200), 1e-9);
        assertEquals(10, SandSailRules.RAMP_TICKS, "half a second");
    }

    @Test
    void onSandUsesTheRampOffSandCoastsToAStop() {
        assertEquals(SandSailRules.CRUISE, SandSailRules.speed(100, true, 0), 1e-9);
        double prev = SandSailRules.speed(100, false, 1);
        assertTrue(prev < SandSailRules.CRUISE, "off sand it is already slowing");
        for (int k = 2; k <= SandSailRules.COAST_TICKS; k++) {
            double v = SandSailRules.speed(100, false, k);
            assertTrue(v < prev, "slower each tick of the coast");
            prev = v;
        }
        assertEquals(0.0, SandSailRules.speed(100, false, SandSailRules.COAST_TICKS + 1), 1e-9);
    }

    @Test
    void onlySandOrAShortCoastKeepsTheSail() {
        assertTrue(SandSailRules.sailing(true, 0));
        assertTrue(SandSailRules.sailing(false, SandSailRules.COAST_TICKS));
        assertFalse(SandSailRules.sailing(false, SandSailRules.COAST_TICKS + 1));
    }

    @Test
    void steeringTurnsTowardTheLookAtALimitedRate() {
        double[] h = SandSailRules.steer(0, 1, 1, 0); // heading +z, look +x: a quarter turn away
        double turned = Math.atan2(h[0], h[1]);
        assertEquals(SandSailRules.MAX_TURN, turned, 1e-9, "one tick turns at most MAX_TURN toward the look");
        assertEquals(1.0, Math.hypot(h[0], h[1]), 1e-9);
        double[] opposite = SandSailRules.steer(0, 1, -1, 0);
        assertEquals(-SandSailRules.MAX_TURN, Math.atan2(opposite[0], opposite[1]), 1e-9, "and the other way for the other side");
    }

    @Test
    void steeringReachesTheLookAndHoldsAnAlignedHeading() {
        double[] h = {0, 1};
        for (int i = 0; i < 20; i++) h = SandSailRules.steer(h[0], h[1], 1, 0);
        assertEquals(1.0, h[0], 1e-9);
        assertEquals(0.0, h[1], 1e-9);
        double[] same = SandSailRules.steer(0.6, 0.8, 3, 4);
        assertEquals(0.6, same[0], 1e-9);
        assertEquals(0.8, same[1], 1e-9);
        double[] keep = SandSailRules.steer(0.6, 0.8, 0, 0);
        assertEquals(0.6, keep[0], 1e-9);
    }
}
