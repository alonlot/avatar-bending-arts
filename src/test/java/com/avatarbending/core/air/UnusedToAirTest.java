package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UnusedToAirTest {
    @Test
    void aMobIsUnusedToAirOnlyDuringItsFirstEncounter() {
        assertTrue(UnusedToAir.inFirstEncounter(-1, 5000), "never seen air: this is the first encounter");
        assertTrue(UnusedToAir.inFirstEncounter(1000, 1000), "the very first hit");
        assertTrue(UnusedToAir.inFirstEncounter(1000, 1000 + UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS));
        assertFalse(UnusedToAir.inFirstEncounter(1000, 1001 + UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS),
                "after the window it has learned");
    }

    @Test
    void theConfusionIsBriefAndFitsInsideTheFirstEncounter() {
        assertEquals(30, UnusedToAir.MIS_TRACK_TICKS, "spec: mis-track briefly (1.5 s)");
        assertTrue(UnusedToAir.MIS_TRACK_TICKS < UnusedToAir.FIRST_ENCOUNTER_WINDOW_TICKS);
    }

    @Test
    void misTrackingEndsOnTime() {
        long until = 1000 + UnusedToAir.MIS_TRACK_TICKS;
        assertTrue(UnusedToAir.stillMisTracking(until, 1000));
        assertTrue(UnusedToAir.stillMisTracking(until, until - 1));
        assertFalse(UnusedToAir.stillMisTracking(until, until), "the window is half-open");
    }
}
