package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PostureRhythmTest {

    @Test
    void theScrollHasTwentyTwoFiguresOverEightPostures() {
        assertEquals(22, WaterScrollForm.FIGURES.size());
        assertEquals(WaterScrollForm.FIGURE_COUNT, WaterScrollForm.FIGURES.size());
        assertEquals(8, WaterScrollForm.POSTURE_COUNT);
        assertEquals(WaterScrollForm.Posture.BEGINNING_POSTURE, WaterScrollForm.FIGURES.get(0));
        assertEquals(WaterScrollForm.Posture.BEGINNING_POSTURE, WaterScrollForm.FIGURES.get(3));
        assertEquals(WaterScrollForm.Posture.WARD_OFF_LEFT, WaterScrollForm.FIGURES.get(4));
        assertEquals(WaterScrollForm.Posture.SQUATTING_WHIP, WaterScrollForm.FIGURES.get(10));
        assertEquals(WaterScrollForm.Posture.SINGLE_WHIP, WaterScrollForm.FIGURES.get(12));
        assertEquals(WaterScrollForm.Posture.SINGLE_WHIP, WaterScrollForm.FIGURES.get(17));
        assertEquals(WaterScrollForm.Posture.PUSH, WaterScrollForm.FIGURES.get(21));
    }

    @Test
    void strikingEveryFigureOnItsBeatPasses() {
        PostureRhythm rhythm = new PostureRhythm();
        for (int i = 0; i < WaterScrollForm.FIGURES.size(); i++) {
            PostureRhythm.Outcome strike = rhythm.onStrike(rhythm.expectedPosture());
            if (i < WaterScrollForm.FIGURES.size() - 1) {
                assertEquals(PostureRhythm.Outcome.CONTINUE, strike, "figure " + i);
                assertEquals(PostureRhythm.Outcome.CONTINUE, rhythm.onBeat(), "beat " + i);
            } else {
                assertEquals(PostureRhythm.Outcome.PASSED, strike);
            }
        }
        assertTrue(rhythm.isOver());
    }

    @Test
    void theWrongTargetFails() {
        PostureRhythm rhythm = new PostureRhythm();
        int wrong = (rhythm.expectedPosture() + 1) % WaterScrollForm.POSTURE_COUNT;
        assertEquals(PostureRhythm.Outcome.FAILED_WRONG_TARGET, rhythm.onStrike(wrong));
        assertTrue(rhythm.isOver());
    }

    @Test
    void anUnstruckBeatFails() {
        PostureRhythm rhythm = new PostureRhythm();
        assertEquals(PostureRhythm.Outcome.FAILED_MISSED_BEAT, rhythm.onBeat());
        assertTrue(rhythm.isOver());
    }

    @Test
    void aDoubleStrikeOnOneBeatDoesNotSkipAFigure() {
        PostureRhythm rhythm = new PostureRhythm();
        int posture = rhythm.expectedPosture();
        rhythm.onStrike(posture);
        assertEquals(PostureRhythm.Outcome.CONTINUE, rhythm.onStrike(posture));
        assertEquals(0, rhythm.figure());
        rhythm.onBeat();
        assertEquals(1, rhythm.figure());
    }

    @Test
    void theLastFigureMustStillBeStruck() {
        PostureRhythm rhythm = new PostureRhythm();
        for (int i = 0; i < WaterScrollForm.FIGURES.size() - 1; i++) {
            rhythm.onStrike(rhythm.expectedPosture());
            rhythm.onBeat();
        }
        assertEquals(PostureRhythm.Outcome.FAILED_MISSED_BEAT, rhythm.onBeat());
    }
}
