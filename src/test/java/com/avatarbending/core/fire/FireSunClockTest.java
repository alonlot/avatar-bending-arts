package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FireSunClockTest {
    @Test
    void solarNoonIsPlusOneAndMidnightIsMinusOne() {
        assertEquals(1f, FireSunClock.sunHeight(6000L), 0.001f);
        assertEquals(-1f, FireSunClock.sunHeight(18000L), 0.001f);
    }

    @Test
    void sunriseAndSunsetAreTheHorizon() {
        assertEquals(0f, FireSunClock.sunHeight(0L), 0.001f);
        assertEquals(0f, FireSunClock.sunHeight(12000L), 0.001f);
    }

    @Test
    void theSunIsUpInTheMorningAndEveningAndDownAtNight() {
        assertTrue(FireSunClock.sunHeight(3000L) > 0f);
        assertTrue(FireSunClock.sunHeight(9000L) > 0f);
        assertTrue(FireSunClock.sunHeight(15000L) < 0f);
    }

    @Test
    void sunHeightRepeatsEveryDayAndToleratesNegativeTime() {
        assertEquals(FireSunClock.sunHeight(6000L), FireSunClock.sunHeight(6000L + 5 * 24000L), 0.001f);
        assertEquals(1f, FireSunClock.sunHeight(6000L - 24000L), 0.001f);
    }

    @Test
    void dayCountIsAFloorDivision() {
        assertEquals(0L, FireSunClock.dayCount(0L));
        assertEquals(0L, FireSunClock.dayCount(23999L));
        assertEquals(1L, FireSunClock.dayCount(24000L));
        assertEquals(-1L, FireSunClock.dayCount(-1L));
    }
}
