package com.avatarbending.ability;

/**
 * The effect sink an ability (or a {@code BendingConstruct}) calls into instead of touching any
 * rendering class directly (master spec 5.2's VfxSpec seam). {@link AbilityContext#vfx()} hands
 * out the player implementation; {@code network.ServerVfxEmitter.forEntity} the construct one.
 * Both only ever serialise the {@link VfxSpec} into a packet and send it - nothing under
 * {@code com.avatarbending.ability} imports a GL/rendering type because of this seam.
 *
 * <p>Plan 1D task F4 (amendment F) added sustained effects: {@link #start}/{@link #startAnchored}
 * return a {@link VfxHandle} with {@code update}/{@code stop}. See {@link VfxSpec} for what each
 * part's fields mean when sustained (emitter base counts become per-tick, ribbons are held,
 * heat sources settle instead of accumulating).
 */
public interface VfxEmitter {

    /** One-shot: every viewer plays the spec once. The spec must not contain anchor-trail
     *  ribbons (there is no anchor); that is rejected with an IllegalArgumentException. */
    void play(VfxSpec spec);

    /**
     * A later beat of an effect the cast already started (a lit torch's flicker): sent like
     * {@link #play} but it is not a cast-time effect, so it is not counted as one and never starts
     * a release clip. Defaults to {@link #play}.
     */
    default void playFollowUp(VfxSpec spec) { play(spec); }

    /** Starts a sustained effect in WORLD space: positions in the spec are world coordinates.
     *  Anchor-trail ribbons are rejected (IllegalArgumentException). */
    VfxHandle start(VfxSpec spec);

    /**
     * Starts a sustained effect ANCHORED to this emitter's source entity (the casting player, or
     * the construct for a construct emitter): every emitter origin, ribbon point and heat position
     * in the spec is an OFFSET from the entity's client-side position, re-read every client tick
     * (ribbons every frame), and anchor-trail ribbons follow the entity's recent path. The effect
     * ends on its own when the entity is removed client-side. Directions (emitter axes) are not
     * rotated with the entity; send an {@link VfxHandle#update} to re-aim.
     */
    VfxHandle startAnchored(VfxSpec spec);
}
