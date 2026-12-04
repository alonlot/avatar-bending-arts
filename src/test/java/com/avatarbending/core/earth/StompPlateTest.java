package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StompPlateTest {
    @Test
    void lineRunsTwoTicksPerBlockAndIsCapped() {
        assertEquals(1, StompPlate.travelTicks(0.0));
        assertEquals(6, StompPlate.travelTicks(3.0));
        assertEquals(10, StompPlate.travelTicks(5.0));
        assertEquals(StompPlate.MAX_TRAVEL_TICKS, StompPlate.travelTicks(40.0));
    }

    @Test
    void plateTipsToThirtyDegreesAndRisesAboutAMetreAndAHalf() {
        assertEquals(0.0, StompPlate.pitchAt(0), 1e-9);
        assertEquals(StompPlate.PITCH_DEG, StompPlate.pitchAt(StompPlate.TIP_TICKS), 1e-9);
        assertTrue(StompPlate.pitchAt(2) > StompPlate.PITCH_DEG / 2, "eased out");
        assertEquals(1.6, StompPlate.highEdge(30.0), 0.2);
        assertEquals(StompPlate.THICKNESS / 2.0, StompPlate.centreHeight(0.0), 1e-9);
    }

    @Test
    void skidIsMostlySideways() {
        double[] s = StompPlate.skid(0, 1, 1);
        assertTrue(Math.abs(s[0]) > Math.abs(s[1]), "sideways beats along");
        assertTrue(s[1] < 0, "a little back toward the caster");
    }
}
