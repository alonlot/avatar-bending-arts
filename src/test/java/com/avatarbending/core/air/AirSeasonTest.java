package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirSeasonTest {
    @Test
    void seasonsRunEightDaysEachStartingWithSpring() {
        assertEquals(AirSeason.Season.SPRING, AirSeason.of(0));
        assertEquals(AirSeason.Season.SPRING, AirSeason.of(7));
        assertEquals(AirSeason.Season.SUMMER, AirSeason.of(8));
        assertEquals(AirSeason.Season.AUTUMN, AirSeason.of(16));
        assertEquals(AirSeason.Season.AUTUMN, AirSeason.of(23));
        assertEquals(AirSeason.Season.WINTER, AirSeason.of(24));
        assertEquals(AirSeason.Season.SPRING, AirSeason.of(32), "the year wraps");
    }

    @Test
    void autumnRecursEveryYearAndNegativeDaysDoNotCrash() {
        assertTrue(AirSeason.isAutumn(16 + 32 * 100));
        assertFalse(AirSeason.isAutumn(15));
        assertDoesNotThrow(() -> AirSeason.of(-1));
        assertEquals(AirSeason.Season.WINTER, AirSeason.of(-1), "floorMod: day -1 is the last day of winter");
    }
}
