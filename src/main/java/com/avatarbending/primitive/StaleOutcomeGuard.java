package com.avatarbending.primitive;

/**
 * Whether an animation outcome that just arrived from the server must be ignored for the local
 * player (Plan 1C fix round, final-review M1). Outcomes travel a round trip: the RECOVER, the
 * fallback RELEASE, or the release clip's cast packet of the PREVIOUS cast can land after the
 * player has already pressed BEND again and predicted a NEW windup. Applying it would stop that
 * new charge on their own screen, and the new windup's server echo would then be swallowed as an
 * "own echo", leaving them with no charge pose at all.
 *
 * <p>The rule: if the actor is the local player and their BEND hold is currently charging, the
 * outcome is stale and must not touch the charge or the clip (VFX still play). Other viewers are
 * never affected: their charge state is driven solely by the server's ordered packets. Pure.
 */
public final class StaleOutcomeGuard {
    private StaleOutcomeGuard() {}

    /**
     * @param actorIsLocalPlayer the outcome is about the player at this keyboard
     * @param localHoldCharging  {@code ChargeInput.isCharging()} for the local BEND hold
     */
    public static boolean ignoreOutcome(boolean actorIsLocalPlayer, boolean localHoldCharging) {
        return actorIsLocalPlayer && localHoldCharging;
    }
}
