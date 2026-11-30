package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure transition detection for LunarEvents: compares the lunar state at two observations and
 * reports the full-moon rise and eclipse start/end between them. A null "before" (first
 * observation after server start) reports nothing, so a restart never replays an announcement.
 */
public final class LunarWatch {
    public enum Event { FULL_MOON_RISE, ECLIPSE_START, ECLIPSE_END }

    public record Phase(boolean fullMoonNight, boolean eclipse) {
        public static Phase at(long dayTime, int periodFullMoons) {
            return new Phase(LunarCalendar.isFullMoonNight(dayTime),
                    LunarEclipseSchedule.isEclipse(dayTime, periodFullMoons));
        }
    }

    private LunarWatch() {}

    public static List<Event> between(Phase before, Phase after) {
        List<Event> events = new ArrayList<>();
        if (before == null || after == null) return events;
        if (!before.fullMoonNight() && after.fullMoonNight()) events.add(Event.FULL_MOON_RISE);
        if (!before.eclipse() && after.eclipse()) events.add(Event.ECLIPSE_START);
        if (before.eclipse() && !after.eclipse()) events.add(Event.ECLIPSE_END);
        return events;
    }
}
