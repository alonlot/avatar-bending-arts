package com.avatarbending.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactionPoseTest {

    @Test
    void flinchLeansBackThenReturnsUpright() {
        float start = ReactionPose.of(ReactionPhase.FLINCH, 0f, 18).tiltDegrees();
        float peak = ReactionPose.of(ReactionPhase.FLINCH, 4.5f, 18).tiltDegrees();
        float end = ReactionPose.of(ReactionPhase.FLINCH, 18f, 18).tiltDegrees();
        assertEquals(0f, start, 1e-4f);
        assertEquals(ReactionPose.FLINCH_TILT, peak, 1e-3f);
        assertEquals(0f, end, 1e-4f);
    }

    @Test
    void skidLeansLessThanFlinch() {
        float s = ReactionPose.of(ReactionPhase.SKID, 3.75f, 15).tiltDegrees();
        assertTrue(s < 0 && s > ReactionPose.FLINCH_TILT);
    }

    @Test
    void fallingThenLyingFlat() {
        assertEquals(ReactionPose.FALL_TILT, ReactionPose.of(ReactionPhase.AIRBORNE, 20f, 20).tiltDegrees(), 1e-4f);
        assertEquals(ReactionPose.FALL_TILT, ReactionPose.of(ReactionPhase.SLIDE, 0f, 11).tiltDegrees(), 1e-4f);
        assertEquals(ReactionPose.LYING_TILT, ReactionPose.of(ReactionPhase.SLIDE, 11f, 11).tiltDegrees(), 1e-4f);
        ReactionPose.Pose down = ReactionPose.of(ReactionPhase.DOWN, 12f, 40);
        assertEquals(-90f, down.tiltDegrees(), 1e-4f);
        assertEquals(ReactionPose.LYING_LIFT, down.lift(), 1e-4f);
    }

    @Test
    void gettingUpRisesFromFlatToUpright() {
        assertEquals(-90f, ReactionPose.of(ReactionPhase.GETUP, 0f, 10).tiltDegrees(), 1e-4f);
        assertEquals(0f, ReactionPose.of(ReactionPhase.GETUP, 10f, 10).tiltDegrees(), 1e-4f);
        float mid = ReactionPose.of(ReactionPhase.GETUP, 5f, 10).tiltDegrees();
        assertEquals(-45f, mid, 1e-3f);
        assertEquals(0f, ReactionPose.of(ReactionPhase.GETUP, 10f, 10).lift(), 1e-4f);
    }

    @Test
    void standingPhasesHaveNoTilt() {
        for (ReactionPhase p : new ReactionPhase[] {ReactionPhase.NONE, ReactionPhase.TRAPPED, ReactionPhase.BREAKOUT}) {
            ReactionPose.Pose pose = ReactionPose.of(p, 5f, 10);
            assertEquals(0f, pose.tiltDegrees());
            assertEquals(0f, pose.lift());
        }
    }
}
