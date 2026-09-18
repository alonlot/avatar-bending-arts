package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterPhaseTest {
    @Test
    void nextCyclesLiquidIceVaporLiquid() {
        assertEquals(WaterPhase.ICE, WaterPhase.LIQUID.next());
        assertEquals(WaterPhase.VAPOR, WaterPhase.ICE.next());
        assertEquals(WaterPhase.LIQUID, WaterPhase.VAPOR.next());
    }

    @Test
    void serializedNamesRoundTrip() {
        for (WaterPhase p : WaterPhase.values()) {
            assertEquals(p, WaterPhase.byName(p.getSerializedName()));
        }
    }

    @Test
    void unknownNameFallsBackToLiquid() {
        assertEquals(WaterPhase.LIQUID, WaterPhase.byName("plasma"));
        assertEquals(WaterPhase.LIQUID, WaterPhase.byName(null));
    }
}
