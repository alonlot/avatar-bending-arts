package com.avatarbending.core.creatures;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HogMonkeyRulesTest {
    @Test
    void leapGoesTheWayItFaces() {
        double[] south = HogMonkeyRules.leapDirection(0f);     // yaw 0 faces +z
        assertEquals(0.0, south[0], 1e-9);
        assertEquals(HogMonkeyRules.LEAP_SPEED, south[1], 1e-9);
        double[] west = HogMonkeyRules.leapDirection(90f);     // yaw 90 faces -x
        assertEquals(-HogMonkeyRules.LEAP_SPEED, west[0], 1e-9);
        assertEquals(0.0, west[1], 1e-9);
    }

    @Test
    void cooldownStaysInTheConfiguredRange() {
        assertEquals(HogMonkeyRules.LEAP_COOLDOWN_MIN, HogMonkeyRules.nextLeapCooldown(0.0));
        assertEquals(HogMonkeyRules.LEAP_COOLDOWN_MAX, HogMonkeyRules.nextLeapCooldown(0.9999999));
        assertEquals(HogMonkeyRules.LEAP_COOLDOWN_MIN, HogMonkeyRules.nextLeapCooldown(-3.0));
        for (double r = 0; r < 1; r += 0.07) {
            int c = HogMonkeyRules.nextLeapCooldown(r);
            assertTrue(c >= HogMonkeyRules.LEAP_COOLDOWN_MIN && c <= HogMonkeyRules.LEAP_COOLDOWN_MAX);
        }
    }

    @Test
    void itLeapsOnlyFromTheGroundOnTheMoveOffCooldownAndNotWhileClimbing() {
        assertTrue(HogMonkeyRules.shouldLeap(true, true, false, 0));
        assertFalse(HogMonkeyRules.shouldLeap(false, true, false, 0));
        assertFalse(HogMonkeyRules.shouldLeap(true, false, false, 0));
        assertFalse(HogMonkeyRules.shouldLeap(true, true, true, 0));
        assertFalse(HogMonkeyRules.shouldLeap(true, true, false, 5));
    }

    @Test
    void aLeapClearsAboutTwoBlocksAndPanicOutrunsAWander() {
        double reach = HogMonkeyRules.leapReach();
        assertTrue(reach > 1.5 && reach < 4.0, "reach " + reach);
        assertTrue(HogMonkeyRules.PANIC_SPEED > HogMonkeyRules.WANDER_SPEED);
    }
}
