package com.avatarbending.primitive;

import java.util.Objects;

/**
 * One sample on one axis of one bone.
 *
 * @param timeSeconds  when this keyframe occurs, matching the JSON's time-keyed object
 * @param valueDegrees the value at this keyframe, in degrees (this plan's convention throughout —
 *                     see Global Constraints for the sign flip playerAnimator applies on import)
 * @param ease         the curve used to LEAVE this keyframe: the segment from this keyframe to the
 *                     next one is eased with this keyframe's ease (playerAnimator's convention, see
 *                     {@link BoneTrack}). The last keyframe's ease is therefore never used.
 */
public record BoneKeyframe(float timeSeconds, float valueDegrees, Ease ease) {
    public BoneKeyframe {
        if (!Float.isFinite(timeSeconds)) throw new IllegalArgumentException("keyframe time must be finite: " + timeSeconds);
        if (!Float.isFinite(valueDegrees)) throw new IllegalArgumentException("keyframe value must be finite: " + valueDegrees);
        Objects.requireNonNull(ease, "ease");
    }
}
