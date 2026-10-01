package com.avatarbending.primitive;

/**
 * Which animation phase the server broadcasts after a release attempt (ruling P13). Pure.
 *
 * <ul>
 *   <li>Refused for any reason: RECOVER, so no viewer is left holding a windup pose.</li>
 *   <li>Fired and emitted at least one VfxSpec: nothing. The {@code SPlayVfxPacket} every viewer
 *       already receives drives the RELEASE clip (Task 5B); a second packet per cast would be
 *       redundant.</li>
 *   <li>Fired but emitted no VfxSpec: RELEASE, as a fallback, so bystanders still see the strike.</li>
 * </ul>
 */
public final class CastAnimationRules {
    private CastAnimationRules() {}

    /** @return the phase to broadcast, or {@code null} for "broadcast nothing". */
    public static AnimationPhase phaseAfterRelease(boolean fired, boolean emittedVfx) {
        if (!fired) return AnimationPhase.RECOVER;
        return emittedVfx ? null : AnimationPhase.RELEASE;
    }
}
