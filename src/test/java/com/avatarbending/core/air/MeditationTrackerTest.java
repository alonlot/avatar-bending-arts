package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MeditationTrackerTest {

    private static void still(MeditationTracker t, int ticks) {
        for (int i = 0; i < ticks; i++) t.tick(true, 10.0, 20.0, false);
    }

    @Test
    void sneakingStillForFiveSecondsIsMeditation() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS);   // first tick only sets the reference position
        assertFalse(t.isMeditating());
        still(t, 1);
        assertTrue(t.isMeditating());
    }

    @Test
    void movingBreaksMeditation() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.tick(true, 10.5, 20.0, false);
        assertFalse(t.isMeditating());
        assertEquals(0, t.stillTicks());
    }

    @Test
    void standingUpOrFightingBreaksMeditation() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.tick(false, 10.0, 20.0, false);
        assertFalse(t.isMeditating(), "not sneaking");
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.tick(true, 10.0, 20.0, true);
        assertFalse(t.isMeditating(), "attacked something recently");
    }

    @Test
    void resetForgetsPosition() {
        MeditationTracker t = new MeditationTracker();
        still(t, MeditationTracker.SETTLE_TICKS + 5);
        t.reset();
        assertEquals(0, t.stillTicks());
        assertFalse(t.isMeditating());
    }
}
