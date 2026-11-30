package com.avatarbending.core.earth;

/**
 * Pure rules of Rock Gloves (earth spec #9): where the two stone hands are torn from, and how rock
 * shoes and magnetization hold a bender on stone. Movement is applied by
 * {@code world.earth.RockShoesBehaviour} / {@code MagnetizationBehaviour}; these are the decisions.
 */
public final class RockGlovesRules {
    /** Blocks per tick magnetization walks up or down a wall. */
    public static final double CLIMB_SPEED = 0.2;
    /** Looking up past this pitch (negative = up) walks up the wall. */
    public static final float CLIMB_PITCH = -15f;
    /** Looking down past this pitch walks down the wall. */
    public static final float DESCEND_PITCH = 30f;
    /** Ideal hand source: one block to the side, half a block ahead of the feet. */
    public static final double HAND_LATERAL = 1.0;
    public static final double HAND_FORWARD = 0.5;
    /** A source must be at least this far to its side and no further behind than this. */
    static final double MIN_LATERAL = 0.4;
    static final double MAX_BEHIND = -0.8;

    private RockGlovesRules() {}

    /** Vertical speed on a wall under magnetization, from the look pitch. */
    public static double climbSpeed(float pitch) {
        if (!Float.isFinite(pitch)) return 0.0;
        if (pitch < CLIMB_PITCH) return CLIMB_SPEED;
        if (pitch > DESCEND_PITCH) return -CLIMB_SPEED;
        return 0.0;
    }

    /** A grip is let go on a fresh sneak press (a sneak already held when the grip began does not count). */
    public static boolean letGo(boolean sneakNow, boolean sneakBefore) {
        return sneakNow && !sneakBefore;
    }

    /** Rock shoes: airborne against a sheer wall the bender clings; under a ceiling they hang. */
    public static EarthGrip shoesGrip(boolean onGround, boolean wall, boolean ceiling, boolean released) {
        if (onGround || released) return EarthGrip.NONE;
        if (ceiling) return EarthGrip.CEILING;
        if (wall) return EarthGrip.WALL;
        return EarthGrip.NONE;
    }

    /**
     * Magnetization: under a ceiling the bender walks upside down; on a wall they walk it (from the
     * ground only when they look up to climb).
     */
    public static EarthGrip magnetGrip(boolean onGround, boolean wall, boolean ceiling, float pitch, boolean released) {
        if (released) return EarthGrip.NONE;
        if (ceiling && !onGround) return EarthGrip.CEILING;
        if (wall && (!onGround || climbSpeed(pitch) > 0)) return EarthGrip.WALL;
        return EarthGrip.NONE;
    }

    /** Walking off the top of a wall: the bender steps over the lip instead of dropping back down it. */
    public static boolean mantle(EarthGrip before, EarthGrip now, boolean onGround, boolean released) {
        return before == EarthGrip.WALL && now == EarthGrip.NONE && !onGround && !released;
    }

    /**
     * How well a ground block at ({@code lateral}, {@code forward}) from the feet (lateral positive =
     * the bender's left) serves as the hand on {@code side} (+1 left, -1 right); lower is better,
     * {@link Double#POSITIVE_INFINITY} when it is on the wrong side or behind the bender.
     */
    public static double handCost(double lateral, double forward, int side) {
        double l = lateral * Math.signum(side);
        if (!(l >= MIN_LATERAL) || !(forward >= MAX_BEHIND)) return Double.POSITIVE_INFINITY;
        double dl = l - HAND_LATERAL;
        double df = forward - HAND_FORWARD;
        return dl * dl + df * df;
    }
}
