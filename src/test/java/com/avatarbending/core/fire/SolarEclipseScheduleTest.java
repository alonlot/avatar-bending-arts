package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SolarEclipseScheduleTest {
    @Test
    void aNewWorldsFirstDayIsNotAnEclipse() {
        // Regression for the plan's day-0 eclipse: it zeroed fire damage and chi regen for every
        // new player's whole first day.
        assertFalse(SolarEclipseSchedule.isEclipseDay(0L));
        assertFalse(SolarEclipseSchedule.isEclipseDay(1L));
    }

    @Test
    void theScheduledDayIsAnEclipseDay() {
        assertTrue(SolarEclipseSchedule.isEclipseDay(SolarEclipseSchedule.ECLIPSE_DAY_OFFSET));
    }

    @Test
    void oneFullPeriodLaterIsAlsoAnEclipseDay() {
        assertTrue(SolarEclipseSchedule.isEclipseDay(
                SolarEclipseSchedule.ECLIPSE_DAY_OFFSET + SolarEclipseSchedule.ECLIPSE_PERIOD_DAYS));
        assertTrue(SolarEclipseSchedule.isEclipseDay(
                SolarEclipseSchedule.ECLIPSE_DAY_OFFSET + 7 * SolarEclipseSchedule.ECLIPSE_PERIOD_DAYS));
    }

    @Test
    void theDaysAroundAnEclipseAreNot() {
        assertFalse(SolarEclipseSchedule.isEclipseDay(SolarEclipseSchedule.ECLIPSE_DAY_OFFSET - 1));
        assertFalse(SolarEclipseSchedule.isEclipseDay(SolarEclipseSchedule.ECLIPSE_DAY_OFFSET + 1));
        assertFalse(SolarEclipseSchedule.isEclipseDay(SolarEclipseSchedule.ECLIPSE_PERIOD_DAYS / 2));
    }

    @Test
    void eclipsesAreRare() {
        int eclipses = 0;
        for (long day = 0; day < 1000; day++) if (SolarEclipseSchedule.isEclipseDay(day)) eclipses++;
        assertEquals(10, eclipses);
    }

    @Test
    void negativeDayCountsAreHandledWithoutThrowing() {
        assertDoesNotThrow(() -> SolarEclipseSchedule.isEclipseDay(-1L));
        // floorMod, not %: day -40 is the same phase as day 60.
        assertTrue(SolarEclipseSchedule.isEclipseDay(
                SolarEclipseSchedule.ECLIPSE_DAY_OFFSET - SolarEclipseSchedule.ECLIPSE_PERIOD_DAYS));
    }
}
