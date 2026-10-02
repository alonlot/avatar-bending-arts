package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.SpringCalendar.TICKS_PER_DAY;
import static org.junit.jupiter.api.Assertions.*;

class SpringCalendarTest {
    @Test
    void firstEightDaysOfEachThirtyTwoDayYearAreSpring() {
        assertTrue(SpringCalendar.isSpring(0L, 8, 32));
        assertTrue(SpringCalendar.isSpring(7 * TICKS_PER_DAY + 23_999L, 8, 32));
        assertFalse(SpringCalendar.isSpring(8 * TICKS_PER_DAY, 8, 32));
        assertFalse(SpringCalendar.isSpring(31 * TICKS_PER_DAY, 8, 32));
        assertTrue(SpringCalendar.isSpring(32 * TICKS_PER_DAY, 8, 32));
    }

    @Test
    void negativeTimeDoesNotThrowAndWrapsBackwards() {
        assertFalse(SpringCalendar.isSpring(-1L, 8, 32)); // day -1 = day 31 of the previous year
    }

    @Test
    void degenerateConfigIsSafe() {
        assertFalse(SpringCalendar.isSpring(0L, 8, 0));
        assertFalse(SpringCalendar.isSpring(0L, 0, 32));
        assertTrue(SpringCalendar.isSpring(31 * TICKS_PER_DAY, 40, 32)); // springDays >= yearDays: always spring
    }
}
