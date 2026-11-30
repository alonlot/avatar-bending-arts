package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LunarCalendarTest {
    private static final long DAY = 24000L;

    @Test
    void moonPhaseMatchesVanillaKnownValues() {
        assertEquals(0, LunarCalendar.moonPhase(0L));
        assertEquals(0, LunarCalendar.moonPhase(23999L));
        assertEquals(1, LunarCalendar.moonPhase(DAY));
        assertEquals(7, LunarCalendar.moonPhase(7 * DAY));
        assertEquals(0, LunarCalendar.moonPhase(8 * DAY));
        assertEquals(4, LunarCalendar.moonPhase(4 * DAY + 18000L));
    }

    @Test
    void moonPhaseUsesVanillaTruncationForNegativeTimes() {
        // vanilla: (int)(dayTime / 24000L % 8L + 8L) % 8 truncates toward zero
        assertEquals(0, LunarCalendar.moonPhase(-1L));
        assertEquals(7, LunarCalendar.moonPhase(-DAY));
    }

    @Test
    void nightIsThirteenThousandToTwentyThreeThousand() {
        assertFalse(LunarCalendar.isNight(12999L));
        assertTrue(LunarCalendar.isNight(13000L));
        assertTrue(LunarCalendar.isNight(22999L));
        assertFalse(LunarCalendar.isNight(23000L));
        assertTrue(LunarCalendar.isNight(5 * DAY + 18000L));
    }

    @Test
    void nightStrengthPeaksAtMidnight() {
        assertEquals(0f, LunarCalendar.nightStrength(6000L), 1e-6f);
        assertEquals(0f, LunarCalendar.nightStrength(13000L), 1e-6f);
        assertEquals(1f, LunarCalendar.nightStrength(18000L), 1e-6f);
        assertEquals(0.5f, LunarCalendar.nightStrength(15500L), 1e-6f);
        assertEquals(0.5f, LunarCalendar.nightStrength(20500L), 1e-6f);
    }

    @Test
    void fullMoonNightNeedsBothPhaseZeroAndNight() {
        assertTrue(LunarCalendar.isFullMoonNight(18000L));
        assertFalse(LunarCalendar.isFullMoonNight(6000L));
        assertFalse(LunarCalendar.isFullMoonNight(DAY + 18000L));
        assertTrue(LunarCalendar.isFullMoonNight(8 * DAY + 14000L));
    }

    @Test
    void moonFullnessIsOneAtFullAndZeroAtNew() {
        assertEquals(1f, LunarCalendar.moonFullness(0), 1e-6f);
        assertEquals(0.75f, LunarCalendar.moonFullness(1), 1e-6f);
        assertEquals(0f, LunarCalendar.moonFullness(4), 1e-6f);
        assertEquals(0.75f, LunarCalendar.moonFullness(7), 1e-6f);
        assertEquals(1f, LunarCalendar.moonFullness(8), 1e-6f);
    }

    @Test
    void dayIndexAndTimeOfDayFloor() {
        assertEquals(3L, LunarCalendar.dayIndex(3 * DAY + 5L));
        assertEquals(5L, LunarCalendar.timeOfDay(3 * DAY + 5L));
        assertEquals(-1L, LunarCalendar.dayIndex(-1L));
        assertEquals(23999L, LunarCalendar.timeOfDay(-1L));
    }
}
