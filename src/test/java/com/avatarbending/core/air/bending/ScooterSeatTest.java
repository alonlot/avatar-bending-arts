package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScooterSeatTest {
    private static int still(int ticks, boolean input, double speed) {
        int n = 0;
        for (int i = 0; i < ticks; i++) n = ScooterSeat.next(n, input, speed);
        return n;
    }

    @Test
    void aRiderWhoStaysStillForASecondSits() {
        assertFalse(ScooterSeat.seated(still(ScooterSeat.STILL_TICKS - 1, false, 0.0)), "19 ticks is not yet a second");
        assertTrue(ScooterSeat.seated(still(ScooterSeat.STILL_TICKS, false, 0.0)), "20 ticks is");
        assertEquals(20, ScooterSeat.STILL_TICKS, "one second");
    }

    @Test
    void anyKeyOrMotionResetsTheCountAndStandsTheRiderUp() {
        int sat = still(40, false, 0.0);
        assertTrue(ScooterSeat.seated(sat));
        assertFalse(ScooterSeat.seated(ScooterSeat.next(sat, true, 0.0)), "a key stands them up at once");
        assertFalse(ScooterSeat.seated(ScooterSeat.next(sat, false, ScooterSeat.STILL_SPEED)), "carried away");
        assertEquals(0, ScooterSeat.next(sat, false, 0.5));
    }

    @Test
    void aSlowDriftStillCountsAsStill() {
        assertTrue(ScooterSeat.seated(still(ScooterSeat.STILL_TICKS, false, ScooterSeat.STILL_SPEED - 0.001)));
    }

    @Test
    void theCountDoesNotGrowWithoutEnd() {
        assertEquals(ScooterSeat.STILL_TICKS + 1, still(500, false, 0.0));
    }

    @Test
    void theSeatedRiderIsLoweredAboutHalfABlock() {
        assertTrue(ScooterSeat.SIT_DROP >= 0.45 && ScooterSeat.SIT_DROP <= 0.65, "drop " + ScooterSeat.SIT_DROP);
    }
}
