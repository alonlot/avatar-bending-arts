package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LunarEclipseScheduleTest {
    private static final long DAY = 24000L;
    /** Full moons fall on days 0, 8, 16, ...; the 8th full moon is day 56. */
    private static final long FIRST_ECLIPSE_DAY = 56L;

    @Test
    void theEighthFullMoonIsEclipsedInsideTheWindow() {
        assertTrue(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 16000L));
        assertTrue(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 19999L));
    }

    @Test
    void theWindowIsHalfOpen() {
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 15999L));
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 20000L));
    }

    @Test
    void aNewWorldsFirstFullMoonIsNotEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(18000L));
    }

    @Test
    void otherFullMoonsAreNotEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(48L * DAY + 18000L));
        assertFalse(LunarEclipseSchedule.isEclipse(64L * DAY + 18000L));
    }

    @Test
    void theSixteenthFullMoonIsEclipsed() {
        assertTrue(LunarEclipseSchedule.isEclipse(120L * DAY + 18000L));
    }

    @Test
    void nonFullMoonNightsAreNeverEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse((FIRST_ECLIPSE_DAY + 1) * DAY + 18000L));
    }

    @Test
    void aPeriodOfOneEclipsesEveryFullMoon() {
        assertTrue(LunarEclipseSchedule.isEclipse(18000L, 1));
        assertTrue(LunarEclipseSchedule.isEclipse(8 * DAY + 18000L, 1));
    }

    @Test
    void negativeTimesAndBadPeriodsAreNeverEclipsed() {
        assertFalse(LunarEclipseSchedule.isEclipse(-DAY + 18000L));
        assertFalse(LunarEclipseSchedule.isEclipse(FIRST_ECLIPSE_DAY * DAY + 18000L, 0));
    }

    @Test
    void nextFullMoonDayIsStrictlyAfterToday() {
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(0L));
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(18000L));
        assertEquals(8L, LunarEclipseSchedule.nextFullMoonDay(7 * DAY + 23999L));
        assertEquals(16L, LunarEclipseSchedule.nextFullMoonDay(8 * DAY + 18000L));
    }
}
