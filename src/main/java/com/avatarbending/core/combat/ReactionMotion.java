package com.avatarbending.core.combat;

import com.avatarbending.core.Element;

/**
 * The velocity a reaction leaves the body with (SPEC 1.3), in blocks per tick. Pure.
 *
 * <p>Flinch and skid only top the push up to a minimum distance, so an ability's own knockback is
 * never doubled; a knockdown replaces the velocity with a fixed launch. The distance a horizontal
 * speed {@code v} covers on the ground is about {@code v / (1 - 0.546)} (vanilla ground drag).
 */
public final class ReactionMotion {
    /** Total ground distance per unit of horizontal speed (1 / (1 - 0.6 * 0.91)). */
    public static final double GROUND_TRAVEL_PER_SPEED = 2.2;
    /** Flinch: pushed back 0.5-1 block; the minimum total push. */
    public static final double FLINCH_MIN_BLOCKS = 0.75;
    /** Skid: slides 1-3 blocks; the minimum total slide. */
    public static final double SKID_MIN_BLOCKS = 2.0;
    /** Knockdown launch, blocks per tick horizontally (0.6-0.9) and upwards. */
    public static final double LAUNCH_SPEED = 0.75;
    public static final double LAUNCH_UP = 0.4;
    /** An air heavy hit throws 6-15 blocks: faster and a little higher. */
    public static final double AIR_LAUNCH_SPEED = 0.9;
    public static final double AIR_LAUNCH_UP = 0.45;
    /** A stronger ability throw is kept, up to this horizontal speed (about 15 blocks in the air). */
    public static final double MAX_LAUNCH_SPEED = 1.2;

    public record Push(double x, double y, double z) {
        public double horizontal() { return Math.hypot(x, z); }
    }

    private ReactionMotion() {}

    /**
     * @param vx current velocity of the body (what the ability already gave it)
     * @param awayX horizontal direction away from the hit (need not be normalised; zero = use the
     *              current velocity direction, else +Z)
     */
    public static Push resolve(HitReaction kind, Element element,
                               double vx, double vy, double vz, double awayX, double awayZ) {
        switch (kind) {
            case FLINCH:
            case SKID: {
                double min = kind == HitReaction.FLINCH ? FLINCH_MIN_BLOCKS : SKID_MIN_BLOCKS;
                double have = Math.hypot(vx, vz) * GROUND_TRAVEL_PER_SPEED;
                if (have >= min) return new Push(vx, vy, vz);
                double[] dir = direction(vx, vz, awayX, awayZ);
                double speed = min / GROUND_TRAVEL_PER_SPEED;
                return new Push(dir[0] * speed, vy, dir[1] * speed);
            }
            case KNOCKDOWN: {
                boolean air = element == Element.AIR;
                double base = air ? AIR_LAUNCH_SPEED : LAUNCH_SPEED;
                double speed = Math.min(Math.max(base, Math.hypot(vx, vz)), MAX_LAUNCH_SPEED);
                double[] dir = direction(vx, vz, awayX, awayZ);
                return new Push(dir[0] * speed, air ? AIR_LAUNCH_UP : LAUNCH_UP, dir[1] * speed);
            }
            default:
                return new Push(vx, vy, vz);
        }
    }

    private static double[] direction(double vx, double vz, double awayX, double awayZ) {
        double len = Math.hypot(awayX, awayZ);
        if (len > 1e-4) return new double[] {awayX / len, awayZ / len};
        len = Math.hypot(vx, vz);
        if (len > 1e-4) return new double[] {vx / len, vz / len};
        return new double[] {0, 1};
    }
}
