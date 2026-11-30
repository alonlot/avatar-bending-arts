package com.avatarbending.core.water;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class HeldWaterTrackerTest {
    private final UUID player = UUID.randomUUID();

    @AfterEach
    void reset() {
        HeldWaterTracker.clearAll();
    }

    @Test
    void nothingHeldByDefault() {
        assertNull(HeldWaterTracker.phaseOf(player));
        assertFalse(HeldWaterTracker.holdsLiquid(player));
    }

    @Test
    void liquidIsLiquidAndIceIsNot() {
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        assertTrue(HeldWaterTracker.holdsLiquid(player));
        HeldWaterTracker.set(player, WaterPhase.ICE);
        assertFalse(HeldWaterTracker.holdsLiquid(player));
        assertEquals(WaterPhase.ICE, HeldWaterTracker.phaseOf(player));
    }

    @Test
    void clearAndNullPhaseBothForget() {
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        HeldWaterTracker.clear(player);
        assertNull(HeldWaterTracker.phaseOf(player));
        HeldWaterTracker.set(player, WaterPhase.VAPOR);
        HeldWaterTracker.set(player, null);
        assertNull(HeldWaterTracker.phaseOf(player));
    }

    @Test
    void playersAreIndependentAndNullIdsAreIgnored() {
        UUID other = UUID.randomUUID();
        HeldWaterTracker.set(player, WaterPhase.LIQUID);
        assertFalse(HeldWaterTracker.holdsLiquid(other));
        assertFalse(HeldWaterTracker.holdsLiquid(null));
        assertDoesNotThrow(() -> HeldWaterTracker.set(null, WaterPhase.LIQUID));
    }
}
