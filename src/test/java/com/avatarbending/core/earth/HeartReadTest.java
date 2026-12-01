package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HeartReadTest {
    @Test
    void aCalmHealthyHeartIsSlowAndTruthful() {
        HeartRead.Reading r = HeartRead.of(false, false, 1f);
        assertEquals(64, r.bpm());
        assertFalse(r.breathingFast());
        assertFalse(r.lying());
    }

    @Test
    void aFreshWoundRacesTheHeart() {
        HeartRead.Reading r = HeartRead.of(true, false, 1f);
        assertTrue(r.bpm() >= 100);
        assertTrue(r.breathingFast());
        assertTrue(r.lying());
    }

    @Test
    void sprintingIsStressToo() {
        assertTrue(HeartRead.of(false, true, 1f).lying());
    }

    @Test
    void lowHealthRaisesTheRateWithoutFlaggingALie() {
        HeartRead.Reading r = HeartRead.of(false, false, 0.1f);
        assertTrue(r.bpm() > 64);
        assertFalse(r.lying());
    }

    @Test
    void badHealthInputIsClamped() {
        assertEquals(64, HeartRead.of(false, false, Float.NaN).bpm());
        assertTrue(HeartRead.of(true, true, -5f).bpm() <= HeartRead.MAX_BPM);
    }
}
