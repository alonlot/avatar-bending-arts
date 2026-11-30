package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class VibrationSenseTest {
    @Test
    void aWalkingPlayerNearbyIsFelt() {
        assertTrue(VibrationSense.perceives(1.0, 0, 0, false, 4.0));
        assertTrue(VibrationSense.perceives(0, 0, VibrationSense.MOVE_THRESHOLD, false, 4.0), "exactly the threshold");
        assertTrue(VibrationSense.perceives(0, 0.5, 0, false, 4.0), "landing from a jump shakes the ground");
        assertTrue(VibrationSense.perceives(0.25, 0, 0.25, false, 4.0), "a diagonal step counts its full length");
        assertTrue(VibrationSense.perceives(1.0, 0, 0, false, VibrationSense.HOSTILE_RANGE), "exactly at range");
    }

    @Test
    void stillnessSneakingAndDistanceAreSilent() {
        assertFalse(VibrationSense.perceives(0, 0, 0, false, 1.0), "standing still");
        assertFalse(VibrationSense.perceives(0.1, 0, 0.1, false, 4.0), "shuffling in place is below the threshold");
        assertFalse(VibrationSense.perceives(1.0, 0, 0, true, 4.0), "sneaking makes no vibration");
        assertFalse(VibrationSense.perceives(1.0, 0, 0, false, VibrationSense.HOSTILE_RANGE + 0.01), "too far");
    }

    @Test
    void theTuningIsTheRuling() {
        assertEquals(6.0, VibrationSense.HOSTILE_RANGE, "P-7: six blocks");
        assertEquals(6000L, VibrationSense.PACIFY_TICKS, "P-7: five minutes");
        assertEquals(16.0, VibrationSense.MUSIC_RADIUS, "P-7: sixteen blocks");
        assertEquals(0, VibrationSense.SAMPLE_TICKS % 2, "goal selection runs on even ticks");
    }

    @Test
    void musicCarriesSixteenBlocks() {
        assertTrue(VibrationSense.hearsMusic(16.0));
        assertFalse(VibrationSense.hearsMusic(16.5));
    }
}
