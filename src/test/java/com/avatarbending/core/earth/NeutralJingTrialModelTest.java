package com.avatarbending.core.earth;

import com.avatarbending.core.earth.NeutralJingTrialModel.Event;
import com.avatarbending.core.earth.NeutralJingTrialModel.Phase;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static com.avatarbending.core.earth.NeutralJingTrialModel.*;
import static org.junit.jupiter.api.Assertions.*;

class NeutralJingTrialModelTest {
    private static final int PADS = 8;

    /** Begins at t=0 and waits the full three minutes with a full Jing meter. Returns the model at t=REQUIRED. */
    private static NeutralJingTrialModel waited() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 42L);
        assertEquals(Event.BEGAN, m.tick(0, true, 0, false));
        Event last = Event.NONE;
        for (int t = 1; t <= REQUIRED_STILL_TICKS; t++) last = m.tick(t, true, 0, true);
        assertEquals(Event.JING_FULL, last);
        return m;
    }

    @Test
    void theTrialBeginsOnlyInTheChamber() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        assertEquals(Event.NONE, m.tick(0, false, 0, true));
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(Event.BEGAN, m.tick(1, true, 0, true));
        assertEquals(Phase.WAITING, m.phase());
        assertTrue(m.isStudent());
    }

    @Test
    void threeFullMinutesOfStillnessAreRequired() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        for (int t = 1; t < REQUIRED_STILL_TICKS; t++) assertNotEquals(Event.JING_FULL, m.tick(t, true, 0, true));
        assertEquals(Phase.WAITING, m.phase(), "3599 still ticks are not enough");
        assertEquals(Event.JING_FULL, m.tick(REQUIRED_STILL_TICKS, true, 0, true));
        assertEquals(Phase.FOLLOWING, m.phase());
    }

    @Test
    void anUnfilledJingMeterHoldsTheWaitOpen() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, false);
        for (int t = 1; t <= REQUIRED_STILL_TICKS + 500; t++) m.tick(t, true, 0, false);
        assertEquals(Phase.WAITING, m.phase(), "still long enough but the meter is not full");
        assertEquals(Event.JING_FULL, m.tick(REQUIRED_STILL_TICKS + 501, true, 0, true));
    }

    @Test
    void movingRestartsTheWaitButIsNotAFailure() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        for (int t = 1; t <= 1000; t++) m.tick(t, true, 0, true);
        assertEquals(Event.STILLNESS_BROKEN, m.tick(1001, true, 0.3, true));
        assertEquals(0, m.stillTicks());
        assertEquals(Phase.WAITING, m.phase());
        assertEquals(Event.NONE, m.tick(1002, true, STILL_EPSILON / 2, true), "a head turn or sway is still");
        assertEquals(1, m.stillTicks());
    }

    @Test
    void leavingTheChamberEndsTheAttemptWithoutACooldown() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        assertEquals(Event.LEFT, m.tick(1, false, 0, true));
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(Event.BEGAN, m.tick(2, true, 0, true));
    }

    @Test
    void failingResetsAndImposesACooldown() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 1L);
        m.tick(0, true, 0, true);
        for (int t = 1; t <= 2000; t++) m.tick(t, true, 0, true);
        assertEquals(Event.FAILED, m.fail(2001));
        assertEquals(Phase.IDLE, m.phase());
        assertEquals(0, m.stillTicks());
        assertEquals(Event.NONE, m.tick(2002, true, 0, true), "cooling down");
        assertEquals(Event.BEGAN, m.tick(2001 + FAIL_COOLDOWN_TICKS, true, 0, true));
        assertEquals(Event.NONE, new NeutralJingTrialModel(PADS, 1L).fail(0), "failing an idle model does nothing");
    }

    @Test
    void theLeadStampsAfterItsDelayAndEarlyStepsAreIgnored() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS;
        int pad = m.currentPad();
        assertEquals(Event.NONE, m.step(t + 1, pad), "the lead has not stamped yet");
        assertEquals(Event.NONE, m.step(t + 2, (pad + 1) % PADS), "wandering before the stamp is not a guess");
        assertEquals(Event.NONE, m.tick(t + LEAD_DELAY_TICKS - 1, true, 0, true));
        assertEquals(Event.STAMP, m.tick(t + LEAD_DELAY_TICKS, true, 0, true));
    }

    @Test
    void matchingEveryStampedPadCompletesTheTrial() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS;
        for (int i = 0; i < SEQUENCE_LENGTH; i++) {
            t += LEAD_DELAY_TICKS;
            assertEquals(Event.STAMP, m.tick(t, true, 0, true));
            Event e = m.step(t + 20, m.currentPad());
            t += 20;
            assertEquals(i == SEQUENCE_LENGTH - 1 ? Event.COMPLETED : Event.MATCH, e);
        }
        assertEquals(Phase.COMPLETE, m.phase());
        assertFalse(m.isStudent());
        assertEquals(Event.NONE, m.fail(t + 1), "a completed trial cannot be failed");
    }

    @Test
    void standingOnTheMatchedPadIsNotAMistake() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        m.tick(t, true, 0, true);
        int first = m.currentPad();
        assertEquals(Event.MATCH, m.step(t + 5, first));
        m.tick(t + LEAD_DELAY_TICKS + 5, true, 0, true);   // the next stamp
        assertEquals(Event.NONE, m.step(t + LEAD_DELAY_TICKS + 6, first), "still standing where you matched");
        assertEquals(1, m.followIndex());
    }

    @Test
    void aWrongPadAfterTheStampRestartsTheFollowOnly() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        m.tick(t, true, 0, true);
        long seedBefore = m.seed();
        int wrong = (m.currentPad() + 1) % PADS;
        assertEquals(Event.MISMATCH, m.step(t + 3, wrong));
        assertEquals(Phase.FOLLOWING, m.phase(), "a guess is not a failure of neutral jing");
        assertEquals(0, m.followIndex());
        assertNotEquals(seedBefore, m.seed(), "a new sequence is drawn");
        assertEquals(NO_STAMP, m.stampTick());
    }

    @Test
    void missingTheWindowRestartsTheFollow() {
        NeutralJingTrialModel m = waited();
        long t = REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        m.tick(t, true, 0, true);
        assertEquals(Event.NONE, m.tick(t + MATCH_WINDOW_TICKS, true, 0, true));
        assertEquals(Event.MISMATCH, m.tick(t + MATCH_WINDOW_TICKS + 1, true, 0, true));
        assertEquals(0, m.followIndex());
    }

    @Test
    void sequencesAreDeterministicInRangeAndNeverRepeatAPadTwiceInARow() {
        int[] a = sequenceFor(7L, PADS);
        assertArrayEquals(a, sequenceFor(7L, PADS));
        assertEquals(SEQUENCE_LENGTH, a.length);
        for (int i = 0; i < a.length; i++) {
            assertTrue(a[i] >= 0 && a[i] < PADS);
            if (i > 0) assertNotEquals(a[i - 1], a[i]);
        }
        assertFalse(Arrays.equals(a, sequenceFor(8L, PADS)), "different seeds, different dances");
    }

    @Test
    void worksAtAnyGameTimeIncludingNegativeOnes() {
        NeutralJingTrialModel m = new NeutralJingTrialModel(PADS, 3L);
        long t = -10_000L;
        assertEquals(Event.BEGAN, m.tick(t, true, 0, true), "no default cooldown blocks an early start");
        for (int i = 1; i <= REQUIRED_STILL_TICKS; i++) m.tick(t + i, true, 0, true);
        t += REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS;
        assertEquals(Event.STAMP, m.tick(t, true, 0, true));
        assertEquals(Event.MATCH, m.step(t + 1, m.currentPad()), "a stamp at a negative time is still a stamp");
    }

    @Test
    void restoreRoundTripsEveryField() {
        NeutralJingTrialModel m = waited();
        m.tick(REQUIRED_STILL_TICKS + LEAD_DELAY_TICKS, true, 0, true);
        NeutralJingTrialModel r = NeutralJingTrialModel.restore(m.padCount(), m.phase(), m.stillTicks(), m.seed(),
                m.followIndex(), m.stampTick(), m.readyTick(), m.lastMatchedPad(), m.cooldownUntil());
        assertEquals(m.phase(), r.phase());
        assertEquals(m.currentPad(), r.currentPad());
        assertEquals(m.stampTick(), r.stampTick());
        assertArrayEquals(m.sequence(), r.sequence());
    }
}
