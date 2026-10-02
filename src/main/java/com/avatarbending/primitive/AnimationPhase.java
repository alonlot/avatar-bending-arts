package com.avatarbending.primitive;

/**
 * The three-beat lifecycle from master spec 7.2, plus MODIFIER for the R-click variant.
 * RECOVER is not backed by a registered clip (see AnimationBinding) — it means "fade to
 * nothing," used when a charge is abandoned instead of released.
 */
public enum AnimationPhase {
    WINDUP, LOOP, RELEASE, RECOVER, MODIFIER
}
