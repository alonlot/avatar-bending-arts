package com.avatarbending.core.earth;

import com.avatarbending.core.earth.NeutralJingTrial.Event;
import com.avatarbending.core.earth.NeutralJingTrial.Phase;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static com.avatarbending.core.earth.NeutralJingTrial.*;
import static org.junit.jupiter.api.Assertions.*;

class NeutralJingTrialTest {
    private static final int PADS = 8;

    /** Begun at t=0, beat 2 passed at t=1; returns the model in COPY. */
    private static NeutralJingTrial listened(long seed) {
        NeutralJingTrial m = new NeutralJingTrial(PADS, seed);
        assertEquals(Event.BEGAN, m.tick(0, true, true, false, 0));
        assertEquals(Event.JING_FULL, m.tick(1, true, true, true, LISTEN_FULL_TICKS));
        assertEquals(Phase.COPY, m.phase());
        return m;
    }

    /** Ticks through the whole show; returns the tick after the last pulse. */
    private static long showAll(NeutralJingTrial m, long from) {
        int pulses = 0;
        long t = from;
        for (; pulses < SEQUENCE_LENGTH; t++) {
            if (m.tick(t, true, true, true, 0) == Event.PULSE) pulses++;
            assertTrue(t < from + 1000, "the show must end");
        }
        return t;
    }

    @Test
    void beginsOnlyInTheChamberAndInTheDark() {
        NeutralJingTrial m = new NeutralJingTrial(PADS, 1L);
        assertEquals(Event.NONE, m.tick(0, false, true, true, 9999));
        assertEquals(Event.NONE, m.tick(1, true, false, true, 9999), "carrying a light: the den does not listen");
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(Event.BEGAN, m.tick(2, true, true, false, 0));
        assertEquals(Phase.LISTENING, m.phase());
        assertTrue(m.active());
    }

    @Test
    void theMeterMustBeFullAndHeldForTheWholeListen() {
        NeutralJingTrial m = new NeutralJingTrial(PADS, 1L);
        m.tick(0, true, true, false, 0);
        assertEquals(Event.NONE, m.tick(1, true, true, false, LISTEN_FULL_TICKS), "not full");
        assertEquals(Event.NONE, m.tick(2, true, true, true, LISTEN_FULL_TICKS - 1), "one tick short");
        assertEquals(Phase.LISTENING, m.phase());
        assertEquals(Event.JING_FULL, m.tick(3, true, true, true, LISTEN_FULL_TICKS));
        assertEquals(Phase.COPY, m.phase());
    }

    @Test
    void anInterruptWhileListeningFailsTheTrial() {
        NeutralJingTrial m = new NeutralJingTrial(PADS, 1L);
        m.tick(0, true, true, false, 0);
        assertEquals(Event.FAILED, m.interrupt());
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(Event.NONE, m.interrupt(), "an idle student has nothing to fail");
    }

    @Test
    void anInterruptDuringTheCopyFailsTheWholeTrial() {
        NeutralJingTrial m = listened(1L);
        assertEquals(Event.FAILED, m.interrupt());
        assertEquals(Phase.IDLE, m.phase());
    }

    @Test
    void leavingTheChamberFailsInEitherBeat() {
        NeutralJingTrial m = new NeutralJingTrial(PADS, 1L);
        m.tick(0, true, true, false, 0);
        assertEquals(Event.LEFT, m.tick(1, false, true, false, 0));
        assertEquals(Phase.IDLE, m.phase());
        NeutralJingTrial c = listened(2L);
        assertEquals(Event.LEFT, c.tick(5, false, true, true, 0));
        assertEquals(Phase.IDLE, c.phase());
    }

    @Test
    void theShowPulsesFourDistinctPadsAtTheirInterval() {
        NeutralJingTrial m = listened(3L);
        int[] seq = m.sequence();
        assertEquals(SEQUENCE_LENGTH, seq.length);
        Set<Integer> distinct = new HashSet<>();
        for (int p : seq) {
            assertTrue(p >= 0 && p < PADS);
            distinct.add(p);
        }
        assertEquals(SEQUENCE_LENGTH, distinct.size(), "a random order of four different pads");
        long first = m.showStart();
        assertEquals(1 + LEAD_IN_TICKS, first);
        assertEquals(Event.NONE, m.tick(first - 1, true, true, true, 0));
        for (int i = 0; i < SEQUENCE_LENGTH; i++) {
            long t = first + (long) i * PULSE_INTERVAL_TICKS;
            if (i > 0) assertEquals(Event.NONE, m.tick(t - 1, true, true, true, 0));
            assertEquals(Event.PULSE, m.tick(t, true, true, true, 0));
            assertEquals(seq[i], m.lastPulsedPad());
        }
    }

    @Test
    void stepsInOrderPass() {
        NeutralJingTrial m = listened(4L);
        long t = showAll(m, 2);
        int[] seq = m.sequence();
        for (int i = 0; i < SEQUENCE_LENGTH; i++) {
            Event e = m.step(t + i, seq[i]);
            assertEquals(i == SEQUENCE_LENGTH - 1 ? Event.PASSED : Event.MATCH, e);
        }
        assertEquals(Phase.PASSED, m.phase());
        assertEquals(Event.NONE, m.interrupt(), "a passed trial cannot be failed");
        assertEquals(Event.NONE, m.tick(t + 100, false, true, true, 0), "nor left");
        assertEquals(Phase.PASSED, m.phase());
    }

    @Test
    void aWrongPadRestartsBeatThreeOnly() {
        NeutralJingTrial m = listened(5L);
        long t = showAll(m, 2);
        int[] seq = m.sequence();
        assertEquals(Event.MATCH, m.step(t, seq[0]));
        int wrong = -1;
        for (int p = 0; p < PADS; p++) if (p != seq[0] && p != seq[1]) { wrong = p; break; }
        assertEquals(Event.WRONG_PAD, m.step(t + 1, wrong));
        assertEquals(Phase.COPY, m.phase(), "a wrong step is not a failure of neutral jing");
        assertEquals(0, m.matched());
        assertEquals(0, m.pulsesShown(), "the badgermoles show the order again");
        assertEquals(t + 1 + LEAD_IN_TICKS, m.showStart());
    }

    @Test
    void standingOnTheMatchedPadIsIgnored() {
        NeutralJingTrial m = listened(6L);
        long t = showAll(m, 2);
        int[] seq = m.sequence();
        assertEquals(Event.MATCH, m.step(t, seq[0]));
        assertEquals(Event.NONE, m.step(t + 1, seq[0]));
        assertEquals(1, m.matched());
        assertEquals(Event.NONE, m.step(t + 2, -1), "off the pads is nothing");
    }

    @Test
    void runningPastTheTimeLimitRestartsBeatThree() {
        NeutralJingTrial m = listened(7L);
        showAll(m, 2);
        long deadline = m.copyDeadline();
        assertEquals(m.showStart() + 3L * PULSE_INTERVAL_TICKS + COPY_TIME_LIMIT_TICKS, deadline);
        m.step(deadline - 5, m.sequence()[0]);
        assertEquals(Event.NONE, m.tick(deadline, true, true, true, 0));
        assertEquals(Event.TIMED_OUT, m.tick(deadline + 1, true, true, true, 0));
        assertEquals(Phase.COPY, m.phase());
        assertEquals(0, m.matched());
    }

    @Test
    void sameSeedSameOrderAndNegativeClocksWork() {
        assertArrayEquals(listened(9L).sequence(), listened(9L).sequence());
        NeutralJingTrial m = new NeutralJingTrial(PADS, 9L);
        long t = -50_000L;
        assertEquals(Event.BEGAN, m.tick(t, true, true, false, 0));
        assertEquals(Event.JING_FULL, m.tick(t + 1, true, true, true, LISTEN_FULL_TICKS));
        assertEquals(Event.PULSE, m.tick(t + 1 + LEAD_IN_TICKS, true, true, true, 0));
    }

    @Test
    void needsEnoughPads() {
        assertThrows(IllegalArgumentException.class, () -> new NeutralJingTrial(3, 0L));
    }
}
