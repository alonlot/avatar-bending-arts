package com.avatarbending.core.sound;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 12: the pure timing of a server-side sound loop (Minecraft cannot loop a server-sent
 * sound, so {@code sound/LoopingSounds} re-sends the clip just before it ends). Every rule the in-game
 * driver relies on is here without a game: the re-emit period, no early or catch-up bursts, the hard
 * cap, a refresh, a restart.
 */
class LoopClockTest {

    @Test
    void thePeriodIsTheClipLengthMinusASmallOverlapAndNeverBelowTheFloor() {
        assertEquals(57, LoopClock.periodFor(60), "a 3 s clip re-emits 3 ticks early so it never gaps");
        assertEquals(LoopClock.MIN_PERIOD_TICKS, LoopClock.periodFor(5), "a tiny clip is floored, not spammed every tick");
        assertEquals(LoopClock.MIN_PERIOD_TICKS, LoopClock.periodFor(0));
        assertEquals(LoopClock.MIN_PERIOD_TICKS, LoopClock.periodFor(-20));
    }

    @Test
    void itEmitsAgainExactlyOnePeriodAfterTheStartAndAgainEveryPeriodAfter() {
        LoopClock c = new LoopClock(100, 60, 400);
        assertEquals(1, c.emissions(), "the start itself is the first emission (the caller plays it at once)");
        for (long now = 101; now < 157; now++) {
            assertEquals(LoopClock.Action.NONE, c.tick(now), "tick " + now + " is before the first re-emit");
        }
        assertEquals(LoopClock.Action.EMIT, c.tick(157));
        assertEquals(2, c.emissions());
        assertEquals(LoopClock.Action.NONE, c.tick(158));
        for (long now = 159; now < 214; now++) assertEquals(LoopClock.Action.NONE, c.tick(now));
        assertEquals(LoopClock.Action.EMIT, c.tick(214));
        assertEquals(3, c.emissions());
    }

    @Test
    void aLoopThatLivesTheWholeCapEmitsTheExpectedNumberOfTimes() {
        LoopClock c = new LoopClock(0, 60, 400);
        int emits = 1;
        long now = 1;
        for (; now < 400; now++) if (c.tick(now) == LoopClock.Action.EMIT) emits++;
        assertEquals(1 + (399 / 57), emits, "start + one per 57 ticks inside the 400-tick cap");
        assertEquals(emits, c.emissions());
        assertEquals(LoopClock.Action.EXPIRED, c.tick(400));
    }

    @Test
    void theHardCapExpiresTheLoopAndItStaysExpired() {
        LoopClock c = new LoopClock(50, 400, 100); // a clip longer than the cap: no re-emit gets in the way
        assertEquals(150, c.deadline());
        assertEquals(LoopClock.Action.NONE, c.tick(149));
        assertEquals(LoopClock.Action.EXPIRED, c.tick(150));
        assertEquals(LoopClock.Action.EXPIRED, c.tick(151));
        assertEquals(LoopClock.Action.EXPIRED, c.tick(100_000), "an expired loop never emits again");
    }

    @Test
    void theCapIsClampedSoNoCallerCanAskForAnUnboundedLoop() {
        assertEquals(LoopClock.MAX_CAP_TICKS, new LoopClock(0, 60, Integer.MAX_VALUE).deadline());
        assertEquals(1, new LoopClock(0, 60, 0).deadline(), "a non-positive cap still lives one tick, then ends");
        assertEquals(1, new LoopClock(0, 60, -50).deadline());
        assertEquals(400, LoopClock.DEFAULT_CAP_TICKS, "20 s");
    }

    @Test
    void aLongStallEmitsOnceNotABurstOfCatchUps() {
        LoopClock c = new LoopClock(100, 60, 400);
        assertEquals(LoopClock.Action.EMIT, c.tick(300));
        assertEquals(2, c.emissions());
        assertEquals(LoopClock.Action.NONE, c.tick(301), "after a stall the next emit is a full period after the late one");
        assertEquals(LoopClock.Action.NONE, c.tick(356));
        assertEquals(LoopClock.Action.EMIT, c.tick(357));
    }

    @Test
    void aRefreshMovesTheDeadlineButNotTheEmitSchedule() {
        LoopClock c = new LoopClock(0, 60, 100);
        c.refresh(90);
        assertEquals(190, c.deadline());
        assertEquals(LoopClock.Action.EMIT, c.tick(100), "the schedule (first re-emit 57, due) is untouched by the refresh");
        assertEquals(LoopClock.Action.NONE, c.tick(110), "the next one is due at 114");
        assertEquals(LoopClock.Action.EXPIRED, c.tick(190));
    }

    @Test
    void aRestartCountsAsAnEmissionAndMovesTheNextOne() {
        LoopClock c = new LoopClock(0, 60, 400);
        c.restart(200);
        assertEquals(2, c.emissions());
        assertEquals(LoopClock.Action.NONE, c.tick(256));
        assertEquals(LoopClock.Action.EMIT, c.tick(257));
    }

    @Test
    void tickCountersThatWrapStayCorrect() {
        long start = Integer.MAX_VALUE - 10L; // the server tick counter is an int: callers widen it to long
        LoopClock c = new LoopClock(start, 60, 400);
        assertEquals(LoopClock.Action.NONE, c.tick(start + 56));
        assertEquals(LoopClock.Action.EMIT, c.tick(start + 57));
    }
}
