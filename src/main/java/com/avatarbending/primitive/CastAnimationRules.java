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

    /** What the client does with an arriving one-shot VfxSpec (ruling R29). */
    public enum VfxRoute {
        /** The caster's own cast emission: starts the release clip, strike delay, fist origin. */
        CAST_START,
        /** Any other effect (a construct's impact, fizzle, travel): drawn at once, no animation side effects. */
        DIRECT
    }

    /**
     * Decides how a one-shot VfxSpec is handled on the client. Only a spec the CASTING PLAYER'S
     * emitter sent at the cast marks the start of a cast. A projectile ability's later impact or
     * travel specs carry the same ability id, but they are emitted by the construct entity long
     * after the cast; treating them as cast starts would restart the release clip, stop the
     * caster's next charge and hold the effect back by the strike delay (R29, final-review minor 4).
     *
     * @param castEmission the packet's {@code castStart} flag (set by {@code ServerVfxEmitter.play}
     *                     only, never by {@code EntityVfxEmitter} or a sustained effect)
     */
    public static VfxRoute routeVfx(boolean castEmission) {
        return castEmission ? VfxRoute.CAST_START : VfxRoute.DIRECT;
    }
}
