package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class BoneTrackTest {

    @Test
    void linearInterpolatesHalfwayBetweenTwoKeyframes() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 10f, Ease.LINEAR));
        assertEquals(5f, track.sample(0.5f), 0.001f);
    }

    // Easing convention (ruling P20, mirrors playerAnimator's KeyframeAnimationPlayer$Axis):
    // the segment A->B is eased with A's ease, so the non-linear ease sits on the FIRST keyframe.

    @Test
    void easeOutQuadFrontLoadsMotionComparedToLinear() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.EASE_OUT_QUAD),
                new BoneKeyframe(1.0f, 100f, Ease.LINEAR));
        float atHalf = track.sample(0.5f);
        assertTrue(atHalf > 50f, "ease-out should be further along than linear by the midpoint");
        assertEquals(75f, atHalf, 0.001f);
    }

    @Test
    void easeInQuadBackLoadsMotionComparedToLinear() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.EASE_IN_QUAD),
                new BoneKeyframe(1.0f, 100f, Ease.LINEAR));
        float atHalf = track.sample(0.5f);
        assertTrue(atHalf < 50f, "ease-in should lag behind linear by the midpoint");
        assertEquals(25f, atHalf, 0.001f);
    }

    @Test
    void theLeavingKeyframesEaseShapesTheSegmentNotTheArrivingOne() {
        // Three keyframes, each segment with a different leaving ease; the last keyframe's ease
        // (EASE_IN_QUAD) must never be used.
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.EASE_OUT_QUAD),
                new BoneKeyframe(1.0f, 100f, Ease.LINEAR),
                new BoneKeyframe(2.0f, 200f, Ease.EASE_IN_QUAD));
        assertEquals(43.75f, track.sample(0.25f), 0.001f, "segment 0->1 uses keyframe 0's ease-out");
        assertEquals(125f, track.sample(1.25f), 0.001f, "segment 1->2 uses keyframe 1's linear");
    }

    @Test
    void easeCurvesMatchPlayerAnimatorsEasingFormulas() {
        // Expected values computed from playerAnimator's core.util.Easing (javap-verified):
        // inQuad t*t, outQuad 1-(1-t)^2, inOutQuad t<.5 ? 2t^2 : 1-(-2t+2)^2/2, LINEAR identity.
        float[] ts = {0.25f, 0.5f, 0.75f};
        float[][] expected = {
                {0.25f, 0.5f, 0.75f},        // LINEAR
                {0.0625f, 0.25f, 0.5625f},   // EASE_IN_QUAD
                {0.4375f, 0.75f, 0.9375f},   // EASE_OUT_QUAD
                {0.125f, 0.5f, 0.875f},      // EASE_IN_OUT_QUAD
        };
        Ease[] eases = {Ease.LINEAR, Ease.EASE_IN_QUAD, Ease.EASE_OUT_QUAD, Ease.EASE_IN_OUT_QUAD};
        for (int e = 0; e < eases.length; e++) {
            for (int i = 0; i < ts.length; i++) {
                assertEquals(expected[e][i], eases[e].apply(ts[i]), 1e-6f, eases[e] + " at t=" + ts[i]);
            }
            assertEquals(0f, eases[e].apply(0f), 1e-6f, eases[e] + " at t=0");
            assertEquals(1f, eases[e].apply(1f), 1e-6f, eases[e] + " at t=1");
        }
    }

    @Test
    void keyframesPassedOutOfOrderAreSortedByTime() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(1.0f, 10f, Ease.LINEAR),
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(2.0f, 30f, Ease.LINEAR));
        assertEquals(5f, track.sample(0.5f), 0.001f);
        assertEquals(20f, track.sample(1.5f), 0.001f);
        assertEquals(0f, track.sample(-1f), 0.001f);
    }

    @Test
    void anEmptyTrackThrows() {
        assertThrows(IllegalArgumentException.class, () -> new BoneTrack());
    }

    @Test
    void samplingAtNaNReturnsTheFirstKeyframesValue() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, -30f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 60f, Ease.LINEAR));
        assertEquals(-30f, track.sample(Float.NaN), 0.001f);
    }

    @Test
    void keyframeRejectsNonFiniteTimeOrValueAndNullEase() {
        assertThrows(IllegalArgumentException.class, () -> new BoneKeyframe(Float.NaN, 0f, Ease.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> new BoneKeyframe(Float.POSITIVE_INFINITY, 0f, Ease.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> new BoneKeyframe(0f, Float.NaN, Ease.LINEAR));
        assertThrows(IllegalArgumentException.class, () -> new BoneKeyframe(0f, Float.NEGATIVE_INFINITY, Ease.LINEAR));
        assertThrows(NullPointerException.class, () -> new BoneKeyframe(0f, 0f, null));
    }

    @Test
    void samplingBeforeTheFirstKeyframeClampsToItsValue() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.5f, -30f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 0f, Ease.LINEAR));
        assertEquals(-30f, track.sample(0f), 0.001f);
    }

    @Test
    void samplingAfterTheLastKeyframeHoldsItsValue() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(0.5f, -30f, Ease.LINEAR));
        assertEquals(-30f, track.sample(5f), 0.001f);
    }

    @Test
    void aSingleKeyframeIsConstantEverywhere() {
        BoneTrack track = new BoneTrack(new BoneKeyframe(0.2f, 42f, Ease.LINEAR));
        assertEquals(42f, track.sample(0f), 0.001f);
        assertEquals(42f, track.sample(99f), 0.001f);
    }

    @Test
    void jsonNamesMatchBlockbenchsBedrockConvention() {
        assertEquals("linear", Ease.LINEAR.jsonName());
        assertEquals("easeInQuad", Ease.EASE_IN_QUAD.jsonName());
        assertEquals("easeOutQuad", Ease.EASE_OUT_QUAD.jsonName());
        assertEquals("easeInOutQuad", Ease.EASE_IN_OUT_QUAD.jsonName());
    }
}
