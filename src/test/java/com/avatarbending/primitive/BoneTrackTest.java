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

    @Test
    void easeOutQuadFrontLoadsMotionComparedToLinear() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 100f, Ease.EASE_OUT_QUAD));
        float atHalf = track.sample(0.5f);
        assertTrue(atHalf > 50f, "ease-out should be further along than linear by the midpoint");
    }

    @Test
    void easeInQuadBackLoadsMotionComparedToLinear() {
        BoneTrack track = new BoneTrack(
                new BoneKeyframe(0.0f, 0f, Ease.LINEAR),
                new BoneKeyframe(1.0f, 100f, Ease.EASE_IN_QUAD));
        float atHalf = track.sample(0.5f);
        assertTrue(atHalf < 50f, "ease-in should lag behind linear by the midpoint");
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
