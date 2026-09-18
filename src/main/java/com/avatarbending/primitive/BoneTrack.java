package com.avatarbending.primitive;

import java.util.Arrays;
import java.util.Comparator;

/**
 * A sorted set of keyframes on one axis, sampled at any point in time. Pure logic.
 *
 * <p><b>Easing convention.</b> The segment from keyframe A to the next keyframe B is eased with
 * <b>A's</b> ease (the curve used to leave A). This mirrors the bundled playerAnimator runtime:
 * {@code dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer$Axis.getValueFromKeyframes}
 * uses the before-keyframe's ease unless {@code KeyframeAnimation.isEasingBefore} is set, and that
 * flag defaults to false and is never set by {@code core.data.gson.GeckoLibSerializer}, the loader
 * for our GeckoLib-format JSON. So an ease authored here must sit on the keyframe that STARTS the
 * motion it shapes, and the JSON must put the same {@code "easing"} on the same keyframe.
 *
 * <p><b>Known runtime differences Task 3 must respect</b> (deliberately not modelled here):
 * <ol>
 *   <li>Before the first keyframe this class holds the first keyframe's value. playerAnimator
 *       instead interpolates from the bone's default value (a synthetic keyframe at the clip's
 *       begin tick, eased INOUTSINE) toward a first keyframe that is not at t=0. Every authored
 *       track must therefore key t=0 for the two to agree.</li>
 *   <li>playerAnimator's loader truncates each keyframe time to whole ticks,
 *       {@code (int)(seconds * 20f)}, and interpolates between those integer ticks. This class uses
 *       the exact float seconds. Authored keyframe times must be whole ticks (multiples of 0.05 s
 *       that survive the float truncation) for the two to agree.</li>
 * </ol>
 */
public class BoneTrack {
    private final BoneKeyframe[] keyframes;

    public BoneTrack(BoneKeyframe... keyframes) {
        if (keyframes.length == 0) throw new IllegalArgumentException("a track needs at least one keyframe");
        this.keyframes = keyframes.clone();
        Arrays.sort(this.keyframes, Comparator.comparingDouble(BoneKeyframe::timeSeconds));
    }

    /** The keyframes, sorted by time. Read-only view, for mirror/drift checks (Task 3). */
    public java.util.List<BoneKeyframe> keyframes() {
        return java.util.List.of(keyframes);
    }

    /**
     * The value at {@code timeSeconds}: clamped to the first keyframe's value before it, held at
     * the last keyframe's value after it. A NaN time returns the first keyframe's value (the rest
     * pose of the clip) rather than propagating NaN into a bone rotation.
     */
    public float sample(float timeSeconds) {
        if (Float.isNaN(timeSeconds) || timeSeconds <= keyframes[0].timeSeconds()) return keyframes[0].valueDegrees();
        BoneKeyframe last = keyframes[keyframes.length - 1];
        if (timeSeconds >= last.timeSeconds()) return last.valueDegrees();

        for (int i = 1; i < keyframes.length; i++) {
            BoneKeyframe after = keyframes[i];
            if (timeSeconds > after.timeSeconds()) continue;

            BoneKeyframe before = keyframes[i - 1];
            float span = after.timeSeconds() - before.timeSeconds();
            // Defensive: unreachable. A zero-length span (two keyframes at the same time) would
            // need before.time < timeSeconds <= after.time == before.time, which cannot hold.
            float t = span <= 0f ? 1f : (timeSeconds - before.timeSeconds()) / span;
            // The BEFORE keyframe's ease shapes the segment (playerAnimator's convention, above).
            float eased = before.ease().apply(Math.max(0f, Math.min(1f, t)));
            return before.valueDegrees() + (after.valueDegrees() - before.valueDegrees()) * eased;
        }
        // Defensive: unreachable. first.time < timeSeconds < last.time, so the loop always returns.
        return last.valueDegrees();
    }
}
