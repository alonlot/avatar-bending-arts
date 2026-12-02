package com.avatarbending.primitive;

import java.util.Objects;

/**
 * An airborne hold chained after a release clip whose movement can outlast it (Jet Propulsion's
 * flight: the thrust and the slow-fall tail keep the caster in the air for a length the clip cannot
 * know). When {@code releaseClip} has played to {@code handoffTick} and the caster is still in the
 * air, the client plays the looping {@code holdClip}; on touchdown (or after {@code maxHoldTicks},
 * or in a liquid) it plays {@code landClip}, which ends at the neutral pose. If the caster is
 * already down at the hand-off, nothing is chained and the release's own recovery plays.
 * Driven by {@link AirborneHoldTracker}; pure data, clip names are this mod's animation ids.
 *
 * @param releaseClip  the release clip that arms the hold
 * @param handoffTick  tick into the release clip where its pose equals the hold clip's first frame
 * @param holdClip     the looping airborne clip
 * @param landClip     the one-shot touchdown clip (starts on the hold pose, ends neutral)
 * @param maxHoldTicks safety bound on the hold, so a missed landing cannot freeze the pose
 * @param ridden       true for a hold that lasts while the caster rides a vehicle (the ice sled's crouch) instead of
 *                     while airborne: "still holding" then means "still a passenger", not "off the ground"
 */
public record AirborneHold(String releaseClip, int handoffTick, String holdClip, String landClip, int maxHoldTicks,
                           boolean ridden) {
    /** The airborne form (flight): held while off the ground. */
    public AirborneHold(String releaseClip, int handoffTick, String holdClip, String landClip, int maxHoldTicks) {
        this(releaseClip, handoffTick, holdClip, landClip, maxHoldTicks, false);
    }

    public AirborneHold {
        Objects.requireNonNull(releaseClip, "releaseClip");
        Objects.requireNonNull(holdClip, "holdClip");
        Objects.requireNonNull(landClip, "landClip");
        if (handoffTick < 0) throw new IllegalArgumentException("handoffTick must be >= 0, was " + handoffTick);
        if (maxHoldTicks <= 0) throw new IllegalArgumentException("maxHoldTicks must be > 0, was " + maxHoldTicks);
        if (holdClip.equals(releaseClip) || landClip.equals(holdClip) || landClip.equals(releaseClip)) {
            throw new IllegalArgumentException("release, hold and land must be three different clips");
        }
    }
}
