package com.avatarbending.ability.fire;

/**
 * The pure safety rules shared by the two movement abilities (Flame Charge, Jet Propulsion; Plan 1D
 * task 14). Every velocity these abilities set on a player goes through here, so the bound is in
 * one tested place: no input (NaN, infinite, zero-length look vector) can produce a non-finite or
 * absurd velocity, and a player who cannot sanely be pushed (riding, gliding on an elytra,
 * spectating, asleep, dead) is never pushed. No Minecraft types.
 */
public final class MovementRules {
    private MovementRules() {}

    /**
     * Whether a player may be launched / steered by a fire movement ability: alive, not a
     * spectator, not a passenger of a vehicle (the vehicle owns their motion), not gliding on an
     * elytra (a velocity written over a glide is a free speed exploit) and not asleep.
     */
    public static boolean canBeMoved(boolean alive, boolean spectator, boolean passenger,
                                     boolean fallFlying, boolean sleeping) {
        return alive && !spectator && !passenger && !fallFlying && !sleeping;
    }

    /**
     * The cooldown (ticks) a refunded no-op cast keeps. The refund hands the chi back, but a cast that
     * did nothing must not be re-castable on the very next tick: with a cooldown of 0 a held key could
     * spam the cast (and its cast-time effect, animation and sound broadcast) every tick for free.
     */
    public static final int REFUND_COOLDOWN_TICKS = 5;

    /** The cooldown left after refunding a no-op cast of an ability whose full cooldown is {@code abilityCooldown}. */
    public static int refundCooldownTicks(int abilityCooldown) {
        return Math.max(0, Math.min(REFUND_COOLDOWN_TICKS, abilityCooldown));
    }

    /** {@code v} limited to {@code [lo, hi]}; a non-finite {@code v} becomes 0 (then limited). */
    public static double clamp(double v, double lo, double hi) {
        double finite = Double.isFinite(v) ? v : 0.0;
        return Math.max(lo, Math.min(hi, finite));
    }

    /**
     * {@code (x, y, z)} scaled down, if needed, so its length is at most {@code max}; any
     * non-finite component is treated as 0.
     */
    public static double[] clampMagnitude(double x, double y, double z, double max) {
        double[] v = {finiteOrZero(x), finiteOrZero(y), finiteOrZero(z)};
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (len > max && len > 0.0) {
            double k = max / len;
            v[0] *= k;
            v[1] *= k;
            v[2] *= k;
        }
        return v;
    }

    /** The horizontal direction of {@code (x, z)} as a unit vector {@code {x, z}}, or {0, 0} if it has none. */
    public static double[] horizontalDir(double x, double z) {
        double fx = finiteOrZero(x), fz = finiteOrZero(z);
        double len = Math.sqrt(fx * fx + fz * fz);
        if (len < 1e-6) return new double[] {0.0, 0.0};
        return new double[] {fx / len, fz / len};
    }

    private static double finiteOrZero(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }
}
