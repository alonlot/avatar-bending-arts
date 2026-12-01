package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IceSledRulesTest {
    @Test
    void theSledSlipsFasterOverIce() {
        assertTrue(IceSledRules.speed(true) > IceSledRules.speed(false));
    }

    @Test
    void aRampHasOneStepPerBlockOfGapNoTallerThanTheWallOrFive() {
        assertEquals(4, IceSledRules.steps(5, 4));
        assertEquals(3, IceSledRules.steps(3, 9), "never taller than the wall");
        assertEquals(5, IceSledRules.steps(12, 9), "at most five");
        assertEquals(1, IceSledRules.steps(5, 0), "at least one step against the wall");
        assertEquals(0, IceSledRules.steps(0, 4), "no wall, no ramp");
    }

    @Test
    void aSheerWallGetsHooksEverySecondBlockAboveTheRamp() {
        assertEquals(2, IceSledRules.hooks(5, 1));
        assertEquals(0, IceSledRules.hooks(5, 4), "the top step is in jumping reach of the top");
        assertEquals(IceSledRules.MAX_HOOKS, IceSledRules.hooks(40, 1));
        assertTrue(IceSledRules.MIST_ICE_TICKS < 100, "mist-step ice is short-lived");
    }
}
