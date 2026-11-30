package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirCastGateTest {
    @Test
    void aCalmBenderIsPerfectlyReliable() {
        for (float roll : new float[] {0f, 0.5f, 0.999f}) {
            assertEquals(20, AirCastGate.cooldownTicks(20, 0f, roll));
            assertFalse(AirCastGate.misfires(0f, 1f, roll));
            assertEquals(1.2f, AirCastGate.regenMultiplier(1.2f, 0f, roll, 0f), 1e-6f);
        }
    }

    @Test
    void attachmentStretchesTheCooldownAcrossTheBand() {
        // 4A SpiritualAwareness: worst band 1.2x..2.0x.
        assertEquals(24, AirCastGate.cooldownTicks(20, 100f, 0f));
        assertEquals(40, AirCastGate.cooldownTicks(20, 100f, 1f));
        assertTrue(AirCastGate.cooldownTicks(20, 100f, 0.5f) >= 20);
    }

    @Test
    void onlyChargedCastsMisfire() {
        assertFalse(AirCastGate.misfires(100f, 0f, 0f), "a tap never misfires (spec: charged abilities)");
        assertTrue(AirCastGate.misfires(100f, 1f, 0f), "worst attachment, full charge, low roll misfires");
        assertFalse(AirCastGate.misfires(100f, 1f, 0.99f), "a high roll still lands");
    }

    @Test
    void regenHasTheHighestFloorAndNeverReachesZero() {
        // Air spec 1: "base chi regen is never zero". Worst case: 4A FLOOR 0.5 x worst band 0.3.
        float worst = AirCastGate.regenMultiplier(0.5f, 100f, 0f, 0f);
        assertTrue(worst > 0.1f, "worst air regen must stay well above zero, was " + worst);
        assertEquals(1.15f * AirCastGate.regenMultiplier(1f, 0f, 0f, 0f),
                AirCastGate.regenMultiplier(1f, 0f, 0f, 0.15f), 1e-6f, "monk robes add 15%");
    }

    @Test
    void nonFiniteInputsAreSafe() {
        assertTrue(AirCastGate.regenMultiplier(Float.NaN, Float.NaN, Float.NaN, Float.NaN) > 0f);
        assertEquals(20, AirCastGate.cooldownTicks(20, Float.NaN, Float.NaN));
        assertFalse(AirCastGate.misfires(Float.NaN, Float.NaN, Float.NaN));
    }
}
