package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ColumnTravelTest {
    @Test
    void theMoundAdvancesAboutThreeQuartersOfABlockPerTick() {
        assertEquals(4, ColumnTravel.travelTicks(3.0));
        assertEquals(ColumnTravel.MAX_TRAVEL_TICKS, ColumnTravel.travelTicks(9.0));
        assertEquals(6, ColumnTravel.travelTicks(4.5));
        assertEquals(1, ColumnTravel.travelTicks(0.2));
    }

    @Test
    void theEruptDelayGrowsWithDistanceAndIsCapped() {
        assertTrue(ColumnTravel.eruptTicks(8, 3) > ColumnTravel.eruptTicks(1, 3));
        assertEquals(ColumnTravel.MAX_ERUPT_TICKS, ColumnTravel.eruptTicks(40, 3));
        assertTrue(ColumnTravel.eruptTicks(0, 3) > ColumnTravel.STAMP_TICKS, "never before the heel lands");
    }

    @Test
    void aTargetColumnIsAtLeastFourTall() {
        assertEquals(4, ColumnTravel.targetHeight(3));
        assertEquals(5, ColumnTravel.targetHeight(5));
    }

    @Test
    void theAxisLeansAwayFromTheCasterByTheLean() {
        double[] h = ColumnTravel.heading(0, 5);
        assertNotNull(h);
        double[] a = ColumnTravel.axis(h, ColumnTravel.LEAN_DEG);
        assertEquals(0.0, a[0], 1e-9);
        assertTrue(a[2] > 0.3 && a[1] > 0.8);
        assertEquals(1.0, Math.sqrt(a[0] * a[0] + a[1] * a[1] + a[2] * a[2]), 1e-9);
        assertEquals(ColumnTravel.LEAN_DEG, Math.toDegrees(Math.atan2(a[2], a[1])), 1e-6);
        assertNull(ColumnTravel.heading(0, 0));
    }
}
