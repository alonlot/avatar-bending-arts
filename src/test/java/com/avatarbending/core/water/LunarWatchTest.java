package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LunarWatchTest {
    private static final long DAY = 24000L;

    @Test
    void firstObservationFiresNothing() {
        assertEquals(List.of(), LunarWatch.between(null, LunarWatch.Phase.at(18000L, 8)));
    }

    @Test
    void enteringAFullMoonNightFiresFullMoonRiseOnce() {
        LunarWatch.Phase dusk = LunarWatch.Phase.at(12980L, 8);
        LunarWatch.Phase night = LunarWatch.Phase.at(13000L, 8);
        LunarWatch.Phase later = LunarWatch.Phase.at(13020L, 8);
        assertEquals(List.of(LunarWatch.Event.FULL_MOON_RISE), LunarWatch.between(dusk, night));
        assertEquals(List.of(), LunarWatch.between(night, later));
    }

    @Test
    void aNonFullMoonNightFiresNothing() {
        assertEquals(List.of(), LunarWatch.between(
                LunarWatch.Phase.at(DAY + 12980L, 8), LunarWatch.Phase.at(DAY + 13000L, 8)));
    }

    @Test
    void eclipseStartAndEndAreBothReported() {
        long d = 56L * DAY;
        assertEquals(List.of(LunarWatch.Event.ECLIPSE_START), LunarWatch.between(
                LunarWatch.Phase.at(d + 15980L, 8), LunarWatch.Phase.at(d + 16000L, 8)));
        assertEquals(List.of(LunarWatch.Event.ECLIPSE_END), LunarWatch.between(
                LunarWatch.Phase.at(d + 19980L, 8), LunarWatch.Phase.at(d + 20000L, 8)));
    }

    @Test
    void jumpingStraightIntoAnEclipseReportsRiseAndStart() {
        long d = 56L * DAY;
        assertEquals(List.of(LunarWatch.Event.FULL_MOON_RISE, LunarWatch.Event.ECLIPSE_START),
                LunarWatch.between(LunarWatch.Phase.at(d + 6000L, 8),
                        LunarWatch.Phase.at(d + 17000L, 8)));
    }
}
