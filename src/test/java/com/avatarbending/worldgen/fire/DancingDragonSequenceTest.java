package com.avatarbending.worldgen.fire;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class DancingDragonSequenceTest {
    @Test
    void firstStepMustBeZero() {
        DragonSequence seq = new DragonSequence();
        assertFalse(seq.step(5, 0L));
        assertEquals(0, seq.progress());
        // Brief deviation (see task-4 report): the brief asserted assertTrue(step(0)) while its
        // own DragonSequence returns true only on completion; step() keeps the completion
        // contract DancingDragonTrial relies on, so acceptance is checked via progress().
        assertFalse(seq.step(0, 0L), "step 0 of 20 is not completion");
        assertEquals(1, seq.progress(), "step 0 is accepted as the first correct step");
    }

    @Test
    void stepsMustArriveInOrder() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        assertFalse(seq.step(2, 1L), "step 2 is not the expected next step (1)");
        assertEquals(0, seq.progress(), "a wrong step resets progress entirely");
    }

    @Test
    void completingAllTwentyStepsSignalsCompletion() {
        DragonSequence seq = new DragonSequence();
        boolean complete = false;
        for (int i = 0; i < DancingDragonTrial.TOTAL_STEPS; i++) {
            complete = seq.step(i, i * 10L);
        }
        assertTrue(complete, "the 20th correct step must report completion");
    }

    @Test
    void tooLongAPauseBetweenStepsResets() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        seq.step(1, 10L);
        assertFalse(seq.step(2, 500L), "a huge gap must reset before checking the step");
        assertEquals(0, seq.progress());
    }

    @Test
    void repeatingStepZeroAfterAResetStartsCleanly() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        seq.step(5, 1L); // wrong -> reset
        assertFalse(seq.step(0, 2L), "step 0 is not a completing step");
        assertEquals(1, seq.progress(), "step 0 restarts the attempt after a reset");
    }

    // Ruling R4: the pad un-powers after RESET_TICKS and re-fires while the player still stands
    // on it, so a repeat of the immediately previous correct step must be a no-op, not a reset.
    @Test
    void repeatingThePreviousCorrectStepIsANoOp() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        seq.step(1, 10L);
        seq.step(2, 20L);
        assertFalse(seq.step(2, 30L), "re-firing the pad just stepped on is not completion");
        assertEquals(3, seq.progress(), "re-firing the pad just stepped on must not reset");
        assertFalse(seq.step(3, 40L));
        assertEquals(4, seq.progress(), "the form continues normally after a repeat");
    }

    // Ruling R4 (documented choice): a repeat does NOT refresh the gap timer, so standing still
    // on one pad cannot stretch the pause between two consecutive correct steps.
    @Test
    void repeatingThePreviousStepDoesNotRefreshTheGapTimer() {
        DragonSequence seq = new DragonSequence();
        seq.step(0, 0L);
        seq.step(1, 10L);
        seq.step(1, 100L); // repeat inside the window, 90 ticks after the last correct step
        assertFalse(seq.step(2, 150L), "140 ticks since step 1: too slow despite the repeat");
        assertEquals(0, seq.progress());
    }

    // The full-form completion resets the sequence so the chamber can be performed again.
    @Test
    void completionResetsForTheNextAttempt() {
        DragonSequence seq = new DragonSequence();
        for (int i = 0; i < DragonSequence.TOTAL_STEPS; i++) seq.step(i, i);
        assertEquals(0, seq.progress());
        assertFalse(seq.step(0, 100L));
        assertEquals(1, seq.progress());
    }

    // Persistence round trip (DancingDragonTrialData saves progress + last step tick).
    @Test
    void restoreClampsAndContinues() {
        DragonSequence seq = new DragonSequence();
        seq.restore(4, 1000L);
        assertEquals(4, seq.progress());
        assertEquals(1000L, seq.lastStepTick());
        assertFalse(seq.step(4, 1050L));
        assertEquals(5, seq.progress());

        DragonSequence bad = new DragonSequence();
        bad.restore(999, 0L);
        assertEquals(0, bad.progress(), "out-of-range saved progress must restore as a fresh attempt");
        bad.restore(-3, 0L);
        assertEquals(0, bad.progress());
    }

    // Fix round 1: pin the gap boundary. Exactly MAX_GAP_TICKS after the last correct step is
    // still in time; one tick more resets before the step is judged.
    @Test
    void gapBoundaryIsInclusiveAtMaxGapTicks() {
        DragonSequence inTime = new DragonSequence();
        inTime.step(0, 1000L);
        assertFalse(inTime.step(1, 1000L + DragonSequence.MAX_GAP_TICKS));
        assertEquals(2, inTime.progress(), "a step exactly MAX_GAP_TICKS later is accepted");

        DragonSequence late = new DragonSequence();
        late.step(0, 1000L);
        assertFalse(late.step(1, 1000L + DragonSequence.MAX_GAP_TICKS + 1));
        assertEquals(0, late.progress(), "a step MAX_GAP_TICKS + 1 later resets the attempt");
    }
}
