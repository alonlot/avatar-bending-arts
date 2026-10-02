package com.avatarbending.ability;

/**
 * A running sustained effect (Plan 1B amendment F, built in Plan 1D task F4): Fire Breathing's
 * held cone, Fire Stream, Blazing Ring's suspended circle, a travelling construct's ember trail.
 * Returned by {@link VfxEmitter#start}/{@link VfxEmitter#startAnchored}; server-side only.
 *
 * <p>Every viewing client re-emits the effect's {@link VfxSpec} every client tick until
 * {@link #stop()}, until its anchor entity disappears client-side, or until its lease runs out:
 * <b>a client drops an effect that has not been started/updated for 10 seconds</b>
 * ({@code SustainedEffects.IDLE_TIMEOUT_TICKS}), so a lost STOP packet can never leave an eternal
 * effect. An effect meant to last longer than that must be renewed by calling {@link #update}
 * (with the same or a new spec) at least every ~10 s - every 100 ticks is a comfortable cadence,
 * and it also lets a viewer who started tracking the caster mid-effect pick it up.
 */
public interface VfxHandle {

    /** The server-allocated id, unique per server run. */
    int id();

    /** Replaces the running effect's spec (and renews its lease). No-op after {@link #stop()}. */
    void update(VfxSpec spec);

    /** Ends the effect on every viewer (held ribbons fade out). Idempotent. */
    void stop();

    boolean isStopped();
}
