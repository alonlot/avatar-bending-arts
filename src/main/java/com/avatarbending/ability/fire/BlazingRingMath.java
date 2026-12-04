package com.avatarbending.ability.fire;

/**
 * The numbers and geometry of Blazing Ring (Fire spec ability 5; canon "blazing rings and arcs /
 * ring of flames"), as pure constants and arithmetic (no Minecraft types, so JUnit tests it).
 *
 * <ul>
 *   <li><b>L, the spin kick</b> ({@code BlazingRing}): a full 360 degree LOW sweeping kick. Every
 *       creature whose box reaches within {@link #SWEEP_RADIUS} blocks of the caster horizontally
 *       and overlaps a low vertical band ({@link #SWEEP_BELOW} below the feet to
 *       {@link #SWEEP_ABOVE} above them) takes damage and is knocked outward; a ring of fire is
 *       left on the ground at the edge of the sweep. The band is what makes it a LOW kick rather
 *       than the plan draft's sphere (labelled deviation): something flying well overhead is
 *       missed.</li>
 *   <li><b>R, the suspended circle</b> ({@code BlazingRingSunWarrior}): a ring of fire hanging in
 *       the air for {@link #RING_LIFE_TICKS} ticks; anything whose box touches the flame band of
 *       the circle is damaged once and thrown outward. The inside of the circle is safe.</li>
 * </ul>
 */
public final class BlazingRingMath {

    // ---- L: the spin kick --------------------------------------------------------------------

    /** Horizontal reach of the sweep, blocks, from the caster's feet to the nearest point of a target's box. */
    public static final double SWEEP_RADIUS = 3.5;
    /** How far below the caster's feet a target's box may end and still be swept (a low kick). */
    public static final double SWEEP_BELOW = 1.0;
    /** How far above the caster's feet the band reaches: waist to chest of a standing creature. */
    public static final double SWEEP_ABOVE = 1.5;
    public static final float SWEEP_DAMAGE = 5.0f;
    /** Blocks per tick of outward push (before knockback resistance). */
    public static final double SWEEP_KNOCKBACK = 0.6;
    public static final double SWEEP_LIFT = 0.4;
    /** Ground flames left on the edge of the sweep, evenly spaced (no vanilla fire blocks are placed). */
    public static final int FIRE_POINTS = 5; // the expanding band is the show; a few candles are the aftermath
    /** Equal to {@link #FIRE_POINTS}: the cap bounds the work of one cast without leaving the ring
     *  lopsided (a smaller cap than points would burn only the first arc of it). */
    public static final int GROUND_FLAME_CAP = FIRE_POINTS;
    /** How long a ground flame burns, ticks: 2 s, the band passes and is gone (the show leaves no lingering candles). */
    public static final int GROUND_FLAME_LIFE_TICKS = 40;
    /** A ground flame hurts what stands in it once per this many ticks. */
    public static final int GROUND_FLAME_PULSE_TICKS = 20;
    /** Damage of one pulse, before the caster's scaling. */
    public static final float GROUND_FLAME_DAMAGE = 1.0f;
    /** Seconds on fire a pulse that landed gives. */
    public static final int GROUND_FLAME_IGNITE_SECONDS = 3;
    /** Horizontal reach of a ground flame (a creature's box this close to its centre is in it). */
    public static final double GROUND_FLAME_RADIUS = 0.9;
    /** Height of the burning column above the ground. */
    public static final double GROUND_FLAME_HEIGHT = 1.6;

    // ---- L: the rolling band (what the viewer sees; the hurt sweep above is resolved at once) ------

    /** Ticks the visible band takes to roll from the caster out to its faded outer edge. */
    public static final int ROLL_TICKS = 15;
    /** The band's radius at tick 0, close round the caster. */
    public static final double ROLL_START_RADIUS = 1.0;
    /** Tick on which the band reaches {@link #SWEEP_RADIUS}, the damage edge. */
    public static final int ROLL_PEAK_TICK = 9;
    /** Radius of the faded outer edge on the last tick, past the damage edge. */
    public static final double ROLL_END_RADIUS = 5.0;

    /**
     * Radius of the rolling band on tick {@code tick} after the sweep: {@link #ROLL_START_RADIUS} to
     * {@link #SWEEP_RADIUS} by {@link #ROLL_PEAK_TICK} (ease-out: it leaves the caster fast), then on to
     * {@link #ROLL_END_RADIUS} by {@link #ROLL_TICKS} at a steady pace. Clamped to the two ends.
     */
    public static double rollRadius(int tick) {
        if (tick <= 0) return ROLL_START_RADIUS;
        if (tick >= ROLL_TICKS) return ROLL_END_RADIUS;
        if (tick <= ROLL_PEAK_TICK) {
            double u = tick / (double) ROLL_PEAK_TICK;
            double eased = 1.0 - (1.0 - u) * (1.0 - u);
            return ROLL_START_RADIUS + (SWEEP_RADIUS - ROLL_START_RADIUS) * eased;
        }
        double u = (tick - ROLL_PEAK_TICK) / (double) (ROLL_TICKS - ROLL_PEAK_TICK);
        return SWEEP_RADIUS + (ROLL_END_RADIUS - SWEEP_RADIUS) * u;
    }

    /** Brightness of the band at {@code radius}: full up to the damage edge, fading to 0.35 at the outer edge. */
    public static float rollIntensity(double radius) {
        if (radius <= SWEEP_RADIUS) return 1.0f;
        double u = Math.min(1.0, (radius - SWEEP_RADIUS) / (ROLL_END_RADIUS - SWEEP_RADIUS));
        return (float) (1.0 - 0.65 * u);
    }

    // ---- R: the suspended circle -------------------------------------------------------------

    public static final double RING_RADIUS = 2.8;
    /** Height of the flame tongues of the drawn circle: a low band (below a standing creature's chest) so the target stays in view. */
    public static final float RING_FLAME_HEIGHT = 0.45f;
    /** Half the width of the flame band (the circle's thickness): the plan's 0.4 sample box. */
    public static final double RING_HALF_WIDTH = 0.4;
    /** Half the height of the flame band around the ring's centre height. */
    public static final double RING_HALF_HEIGHT = 1.0;
    public static final float RING_DAMAGE = 3.0f;
    public static final double RING_KNOCKBACK = 0.4;
    public static final double RING_LIFT = 0.3;
    /** Seconds a creature touched by the circle burns (only if the hit actually landed). */
    public static final int RING_IGNITE_SECONDS = 2;
    /** Ticks the circle hangs (5 s: "persist for several seconds"). Below the client's 200 tick
     *  sustained-effect lease, so it never needs renewing. */
    public static final int RING_LIFE_TICKS = 100;
    /** How far ahead of the eye the circle is placed. */
    public static final double RING_RANGE = 6.0;
    /** The circle's centre sits this far above a floor it is placed on (and below a ceiling). */
    public static final double RING_HANG = 1.0;

    private BlazingRingMath() {}

    // ---- box geometry -------------------------------------------------------------------------

    /** Squared horizontal distance from the point (cx, cz) to the nearest point of the box's
     *  footprint; 0 when the point is inside it. */
    public static double nearestHorizontalSq(double cx, double cz,
                                             double minX, double minZ, double maxX, double maxZ) {
        double dx = Math.max(Math.max(minX - cx, 0.0), cx - maxX);
        double dz = Math.max(Math.max(minZ - cz, 0.0), cz - maxZ);
        return dx * dx + dz * dz;
    }

    /** Squared horizontal distance from (cx, cz) to the FARTHEST corner of the box's footprint. */
    public static double farthestHorizontalSq(double cx, double cz,
                                              double minX, double minZ, double maxX, double maxZ) {
        double dx = Math.max(Math.abs(minX - cx), Math.abs(maxX - cx));
        double dz = Math.max(Math.abs(minZ - cz), Math.abs(maxZ - cz));
        return dx * dx + dz * dz;
    }

    /**
     * Whether the spin kick reaches a target box: some part of its footprint is within
     * {@code radius} of the centre horizontally, and its vertical extent overlaps the band from
     * {@code below} under the centre height to {@code above} over it. Edges count (inclusive).
     */
    public static boolean inSweep(double cx, double cy, double cz, double radius, double below, double above,
                                  double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (maxY < cy - below || minY > cy + above) return false;
        return nearestHorizontalSq(cx, cz, minX, minZ, maxX, maxZ) <= radius * radius;
    }

    /**
     * Whether a target box touches the flame band of a horizontal circle of {@code radius} around
     * (cx, cz) at height {@code cy}: the band is the circle widened by {@code halfWidth} each way
     * horizontally and by {@code halfHeight} each way vertically. A box entirely inside the circle
     * (closer than radius - halfWidth even at its far corner) or entirely outside it is NOT touched;
     * a box that straddles the line is. (A box's footprint is a connected set, so it reaches the
     * band exactly when its nearest point is no farther than the band's outer edge and its
     * farthest point no nearer than the band's inner edge.)
     */
    public static boolean touchesRing(double cx, double cy, double cz, double radius,
                                      double halfWidth, double halfHeight,
                                      double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (maxY < cy - halfHeight || minY > cy + halfHeight) return false;
        double outer = radius + halfWidth;
        double inner = Math.max(0.0, radius - halfWidth);
        return nearestHorizontalSq(cx, cz, minX, minZ, maxX, maxZ) <= outer * outer
                && farthestHorizontalSq(cx, cz, minX, minZ, maxX, maxZ) >= inner * inner;
    }

    // ---- knockback ----------------------------------------------------------------------------

    /**
     * The velocity to ADD to a struck creature: {@code horizontal} blocks per tick directly away
     * from the centre (dx, dz is target minus centre) plus {@code lift} upward, both scaled by
     * {@code 1 - resistance} (the creature's knockback resistance, clamped to 0..1). A target
     * exactly over the centre has no outward direction (the plan's {@code normalize()} produced NaN
     * here): it is simply lifted. Always finite.
     *
     * @return {x, y, z}
     */
    public static double[] knockback(double dx, double dz, double horizontal, double lift, double resistance) {
        double keep = 1.0 - Math.max(0.0, Math.min(1.0, Double.isNaN(resistance) ? 0.0 : resistance));
        double len = Math.sqrt(dx * dx + dz * dz);
        if (!(len > 1e-6) || !Double.isFinite(len)) return new double[] {0.0, lift * keep, 0.0};
        return new double[] {dx / len * horizontal * keep, lift * keep, dz / len * horizontal * keep};
    }

    // ---- placement ----------------------------------------------------------------------------

    /**
     * {@code count} points evenly spaced on the horizontal circle of {@code radius} around
     * (cx, cz), starting due +X and going round.
     *
     * @return one {x, z} pair per point
     */
    public static double[][] circlePoints(double cx, double cz, double radius, int count) {
        int n = Math.max(0, count);
        double[][] out = new double[n][2];
        for (int i = 0; i < n; i++) {
            double angle = (Math.PI * 2.0 * i) / n;
            out[i][0] = cx + Math.cos(angle) * radius;
            out[i][1] = cz + Math.sin(angle) * radius;
        }
        return out;
    }

    /**
     * How far to move the circle's centre vertically from the surface point it was aimed at, given
     * the aimed face's vertical step ({@code +1} the top of a block, {@code -1} the underside of a
     * ceiling, {@code 0} the side of a wall): up off a floor, down off a ceiling, none on a wall.
     */
    public static double hangOffset(int faceStepY) {
        return faceStepY > 0 ? RING_HANG : faceStepY < 0 ? -RING_HANG : 0.0;
    }
}
