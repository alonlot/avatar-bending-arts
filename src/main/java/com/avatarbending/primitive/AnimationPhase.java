package com.avatarbending.primitive;

/**
 * The three-beat lifecycle from master spec 7.2, plus MODIFIER for the R-click variant.
 * RECOVER is not backed by a registered clip (see AnimationBinding) — it means "fade to
 * nothing," used when a charge is abandoned instead of released.
 * CHARGED_RELEASE is the RELEASE of a cast released at (or near) full charge, for an ability that
 * registers its own charged clip ({@link AnimationBinding#registerChargedRelease}); the server picks
 * it from its authoritative charge and broadcasts it like RELEASE, so the caster and every bystander
 * play the same clip. Appended last so the packet ordinals of the older phases never move.
 */
public enum AnimationPhase {
    WINDUP, LOOP, RELEASE, RECOVER, MODIFIER, CHARGED_RELEASE
}
