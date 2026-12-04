package com.avatarbending.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatClientConfigTest {

    @Test
    void defaultsApplyBeforeTheConfigHasLoaded() {
        assertEquals(1.0f, CombatClientConfig.flashStrength());
        assertEquals(0, CombatClientConfig.hitStopTicks());
        assertTrue(CombatClientConfig.flashesOn());
    }

    @Test
    void flashStrengthIsClampedToZeroThroughOne() {
        assertEquals(0f, CombatClientConfig.clampStrength(-0.5f));
        assertEquals(0.4f, CombatClientConfig.clampStrength(0.4f));
        assertEquals(1f, CombatClientConfig.clampStrength(3f));
    }

    @Test
    void hitStopIsClampedToZeroThroughThree() {
        assertEquals(0, CombatClientConfig.clampHitStop(-2));
        assertEquals(2, CombatClientConfig.clampHitStop(2));
        assertEquals(3, CombatClientConfig.clampHitStop(9));
        assertEquals(3, CombatClientConfig.HIT_STOP_MAX);
    }
}
