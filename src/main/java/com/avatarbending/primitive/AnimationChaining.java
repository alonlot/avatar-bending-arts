package com.avatarbending.primitive;

/**
 * The windup-to-loop hand-off rule (Plan 1C Task 6): once a charge's windup clip has reached its
 * end and the player is still holding the ability, switch to its charge-stance loop. Pure, so the
 * condition is unit-testable independent of playerAnimator; {@code client/anim/PlayerAnimDriver}
 * supplies the clip's tick numbers at runtime.
 *
 * <p><b>Why "the windup is still playing" is not playerAnimator's {@code isActive()}</b>
 * (Task 3 minor M1). A non-looping clip keeps {@code isActive()} true for 3 ticks AFTER its last
 * keyframe ({@code stopTick = endTick + 3}) but holds that last pose for only about one of them,
 * then fades toward vanilla. Waiting for {@code isActive()} to turn false would therefore hand off
 * after a visible fade-out and freeze-frame. Instead the loop is started early enough that its
 * cross-fade (which blends against the still-ticking windup) finishes on the windup's last tick:
 * {@link #handoffTick}.
 */
public final class AnimationChaining {
    private AnimationChaining() {}

    /** The hand-off rule itself: loop once the windup is done, only while still charging. */
    public static boolean shouldStartLoop(boolean stillCharging, boolean windupStillPlaying) {
        return stillCharging && !windupStillPlaying;
    }

    /**
     * The windup tick at which the loop's cross-fade must begin so that it ends exactly on the
     * windup's last keyframe tick, while the windup is still holding that pose. Never negative:
     * a windup shorter than the fade hands off at once.
     *
     * @param lastKeyframeTick the windup's last keyframe ({@code KeyframeAnimation.endTick})
     * @param fadeTicks        the cross-fade length used by {@code PlayerAnimDriver.play}
     */
    public static int handoffTick(int lastKeyframeTick, int fadeTicks) {
        return Math.max(0, lastKeyframeTick - Math.max(0, fadeTicks));
    }

    /**
     * Whether the windup should still be left alone this tick: it is running and has not yet
     * reached {@link #handoffTick}.
     *
     * @param clipActive       playerAnimator's {@code isActive()} for the current clip; false for
     *                         no clip, a clip that already finished, or a stopped one
     * @param currentTick      the clip's own tick counter ({@code getCurrentTick()})
     * @param lastKeyframeTick the windup's {@code endTick}
     * @param fadeTicks        the cross-fade length
     */
    public static boolean windupStillPlaying(boolean clipActive, int currentTick,
                                             int lastKeyframeTick, int fadeTicks) {
        return clipActive && currentTick < handoffTick(lastKeyframeTick, fadeTicks);
    }
}
