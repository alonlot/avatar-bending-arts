package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthWaveRulesTest {

    @Test
    void aHeldWaveRidesLongerAndJingStretchesItWithinTheCap() {
        assertEquals(60, EarthWaveRules.rideTicks(0f, 1f), "a tap rides 3 s");
        assertEquals(160, EarthWaveRules.rideTicks(1f, 1f), "a full hold rides 8 s");
        assertTrue(EarthWaveRules.rideTicks(0.5f, 1f) > 60 && EarthWaveRules.rideTicks(0.5f, 1f) < 160);
        assertEquals(320, EarthWaveRules.rideTicks(1f, 3f), "full Jing is capped");
        assertEquals(120, EarthWaveRules.rideTicks(0f, 2f));
        assertEquals(60, EarthWaveRules.rideTicks(Float.NaN, Float.NaN), "garbage reads as a plain tap");
    }

    @Test
    void theWaveRampsUpToATopSpeedThatGrowsWithTheHold() {
        double tap = EarthWaveRules.topSpeed(0f);
        double full = EarthWaveRules.topSpeed(1f);
        assertTrue(full > tap);
        assertEquals(EarthWaveRules.START_SPEED, EarthWaveRules.speedAt(0, full), 1e-9);
        double last = 0;
        for (int t = 0; t <= EarthWaveRules.RAMP_TICKS + 3; t++) {
            double v = EarthWaveRules.speedAt(t, full);
            assertTrue(v >= last, "never slows while ramping, t=" + t);
            last = v;
        }
        assertEquals(full, EarthWaveRules.speedAt(EarthWaveRules.RAMP_TICKS, full), 1e-9);
        assertEquals(1.45f, EarthWaveRules.crestScale(1f), 1e-6f, "a full hold raises a taller crest");
    }

    @Test
    void theGrindingLoopIsPitchedToTheSpeed() {
        assertTrue(EarthWaveRules.loopPitch(EarthWaveRules.FULL_TOP_SPEED) > EarthWaveRules.loopPitch(EarthWaveRules.START_SPEED));
        assertEquals(1.3f, EarthWaveRules.loopPitch(EarthWaveRules.FULL_TOP_SPEED), 1e-5f);
        assertEquals(1.4f, EarthWaveRules.loopPitch(5.0), 1e-6f, "clamped");
    }

    @Test
    void theWaveRollsUpOneBlockFollowsDropsAndBreaksAgainstWalls() {
        assertEquals(EarthWaveRules.Step.LEVEL, EarthWaveRules.step(0, true));
        assertEquals(EarthWaveRules.Step.UP, EarthWaveRules.step(1, true));
        assertEquals(EarthWaveRules.Step.BLOCKED, EarthWaveRules.step(2, true), "a two-high wall stops it");
        assertEquals(EarthWaveRules.Step.BLOCKED, EarthWaveRules.step(0, false), "no head room for the rider");
        assertEquals(EarthWaveRules.Step.DOWN, EarthWaveRules.step(-3, true));
        assertEquals(EarthWaveRules.Step.CLIFF, EarthWaveRules.step(-4, true));
        assertEquals(EarthWaveRules.Step.CLIFF, EarthWaveRules.step(null, true), "nothing below: it falls apart");
    }

    @Test
    void theSurgeRunsEightBlocksAtAPlainReleaseWithinBounds() {
        assertEquals(8, EarthWaveRules.surgeLength(1f));
        assertEquals(14, EarthWaveRules.surgeLength(3f));
        assertEquals(8, EarthWaveRules.surgeLength(0.2f), "the release never shrinks it below plain");
    }

    @Test
    void theElevatorClimbsTheLookedAtFaceElseTheTallest() {
        // N, S, E, W
        assertEquals(2, EarthWaveRules.elevatorFace(new int[]{3, 0, 5, 0}, 2), "the looked-at face wins");
        assertEquals(0, EarthWaveRules.elevatorFace(new int[]{3, 0, 5, 0}, 0), "even over a taller one");
        assertEquals(2, EarthWaveRules.elevatorFace(new int[]{3, 0, 5, 0}, 1), "else the tallest");
        assertEquals(0, EarthWaveRules.elevatorFace(new int[]{4, 0, 4, 1}, 3), "a 1-high step is walked, not ridden");
        assertEquals(-1, EarthWaveRules.elevatorFace(new int[]{0, 1, 13, 0}, 2), "nothing climbable");
        assertTrue(EarthWaveRules.elevatorSpeed(0, 5) > 0.1);
        assertTrue(EarthWaveRules.elevatorSpeed(2.5, 5) > EarthWaveRules.elevatorSpeed(4.9, 5), "eases out at the top");
    }
}
