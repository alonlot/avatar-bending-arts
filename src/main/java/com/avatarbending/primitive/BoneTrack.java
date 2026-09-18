package com.avatarbending.primitive;

import java.util.Arrays;
import java.util.Comparator;

/** A sorted set of keyframes on one axis, sampled at any point in time. Pure logic. */
public class BoneTrack {
    private final BoneKeyframe[] keyframes;

    public BoneTrack(BoneKeyframe... keyframes) {
        if (keyframes.length == 0) throw new IllegalArgumentException("a track needs at least one keyframe");
        this.keyframes = keyframes.clone();
        Arrays.sort(this.keyframes, Comparator.comparingDouble(BoneKeyframe::timeSeconds));
    }

    public float sample(float timeSeconds) {
        if (timeSeconds <= keyframes[0].timeSeconds()) return keyframes[0].valueDegrees();
        BoneKeyframe last = keyframes[keyframes.length - 1];
        if (timeSeconds >= last.timeSeconds()) return last.valueDegrees();

        for (int i = 1; i < keyframes.length; i++) {
            BoneKeyframe after = keyframes[i];
            if (timeSeconds > after.timeSeconds()) continue;

            BoneKeyframe before = keyframes[i - 1];
            float span = after.timeSeconds() - before.timeSeconds();
            float t = span <= 0f ? 1f : (timeSeconds - before.timeSeconds()) / span;
            float eased = after.ease().apply(Math.max(0f, Math.min(1f, t)));
            return before.valueDegrees() + (after.valueDegrees() - before.valueDegrees()) * eased;
        }
        return last.valueDegrees();
    }
}
