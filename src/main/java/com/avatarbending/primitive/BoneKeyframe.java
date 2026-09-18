package com.avatarbending.primitive;

/**
 * One sample on one axis of one bone.
 *
 * @param timeSeconds  when this keyframe occurs, matching the JSON's time-keyed object
 * @param valueDegrees the value at this keyframe, in degrees (this plan's convention throughout —
 *                     see Global Constraints for the sign flip playerAnimator applies on import)
 * @param ease         the curve used to approach THIS keyframe from the previous one
 */
public record BoneKeyframe(float timeSeconds, float valueDegrees, Ease ease) {}
