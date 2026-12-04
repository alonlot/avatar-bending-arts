package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;

/**
 * The pure geometry and numbers of the two flat fire sheets that TRAVEL along the ground: Leg Forms'
 * kick wave (a long low sheet thrown from the kicking foot, canon: Azula's kick on the cable car)
 * and Fire Blade's thrown horizontal crescent (canon: Zuko's two-arm swing in a horse stance). No
 * Minecraft types, so every edge case is JUnit-testable ({@code FireSheetMathTest}).
 *
 * <p>Both sheets are piercing projectiles ({@code FireSheetConstruct}) whose box test is a creature's
 * box grown by {@code halfWidth} on both horizontal axes and {@code halfHeight} vertically, so what
 * is drawn (a sheet {@code width} wide and {@code height} high) is what hurts.
 */
public final class FireSheetMath {

    // ---- Leg Forms: the kick wave --------------------------------------------------------------

    /** Width of the kick wave, blocks. */
    public static final double WAVE_WIDTH = 3.0;
    /** Height of the kick wave, blocks: a low sheet at the shins and knees. */
    public static final double WAVE_HEIGHT = 0.8;
    /** Blocks per tick (1.5 = 30 blocks/s, 12 blocks in 8 ticks: the sheet is seen racing away, not teleporting). */
    public static final double WAVE_SPEED = FireTimings.SHEET_SPEED;
    /** How far the wave flies, blocks. */
    public static final double WAVE_RANGE = 12.0;
    /** Height of the wave's centre above the caster's feet (the shins and knees). */
    public static final double WAVE_RISE = 0.55;
    /** How far in front of the feet the wave leaves (the extended foot). */
    public static final double WAVE_FOOT_REACH = 0.9;
    public static final float WAVE_DAMAGE = 7.0f;
    public static final int WAVE_IGNITE_SECONDS = 2;
    /** Horizontal shove along the travel, blocks per tick, and the lift (both scaled by 1 - resistance). */
    public static final double WAVE_KNOCKBACK = 0.9;
    public static final double WAVE_LIFT = 0.3;

    // ---- Fire Blade: the thrown crescent -------------------------------------------------------

    /** Width of the crescent, blocks (about two body widths and then some, as the show's). */
    public static final double CRESCENT_WIDTH = 2.4;
    public static final double CRESCENT_HEIGHT = 2.6;
    public static final double CRESCENT_SPEED = FireTimings.SHEET_SPEED;
    public static final double CRESCENT_RANGE = 8.0;
    /** Height of the crescent's centre above the feet: the waist. */
    public static final double CRESCENT_RISE = 1.3;
    public static final double CRESCENT_FORE_REACH = 0.9;
    public static final float CRESCENT_DAMAGE = 6.0f;
    /** The thrown crescent is a volley of this many near-vertical claw arcs on staggered ticks. */
    public static final int CRESCENT_ARCS = 3;
    /** Server ticks between two arcs of the volley (arcs at ticks 0, 2, 4). */
    public static final int CRESCENT_ARC_STAGGER_TICKS = 2;
    /** Radius of the small ring of flame at the caster's waist on the swing (kept small: the claw is the picture). */
    public static final double WRAP_RADIUS = 0.8;

    /** Ticks a sheet stays on screen after it has run out of range: the curling tail. */
    public static final int TAIL_TICKS = 10;

    private FireSheetMath() {}

    /**
     * The unit horizontal direction of a look: its XZ part normalised. A look with no horizontal part
     * (straight up or down), or a non-finite one, falls back to the facing of {@code yawDegrees}
     * (Minecraft: yaw 0 = +Z, 90 = -X).
     */
    public static double[] horizontal(double[] look, double yawDegrees) {
        if (look != null && look.length == 3 && Double.isFinite(look[0]) && Double.isFinite(look[2])) {
            double h = Math.hypot(look[0], look[2]);
            if (h > 1e-6) return new double[] {look[0] / h, 0.0, look[2] / h};
        }
        double yaw = Math.toRadians(Double.isFinite(yawDegrees) ? yawDegrees : 0.0);
        return new double[] {-Math.sin(yaw), 0.0, Math.cos(yaw)};
    }

    /** Where a sheet leaves: {@code reach} blocks along {@code dir} from the feet, {@code rise} up. */
    public static double[] start(double[] feet, double[] dir, double reach, double rise) {
        return new double[] {feet[0] + dir[0] * reach, feet[1] + rise, feet[2] + dir[2] * reach};
    }

    /** Half the width: how far a creature's box is grown sideways for the hit test. */
    public static double halfWidth(double width) {
        return width / 2.0;
    }

    /** How far a creature's box is grown along the travel (a sheet is thin front to back). */
    public static final double DEPTH_GROW = 0.3;

    /**
     * How far a creature's box is grown on each axis {@code {x, y, z}} for a sheet {@code width} wide
     * and {@code height} high travelling along the horizontal unit {@code dir}: half the width sideways
     * (the horizontal perpendicular of {@code dir}), {@link #DEPTH_GROW} along it, half the height up
     * and down.
     */
    public static double[] inflation(double[] dir, double width, double height) {
        double lx = Math.abs(-dir[2]), lz = Math.abs(dir[0]); // the sideways axis, as unit components
        double half = halfWidth(width);
        return new double[] {
                DEPTH_GROW + (half - DEPTH_GROW) * lx,
                height / 2.0,
                DEPTH_GROW + (half - DEPTH_GROW) * lz};
    }

    /**
     * Whether a sheet moving from {@code from} to {@code to} in one step touches the box
     * {@code boxMin..boxMax} once the box is grown by {@code grow} ({@link #inflation}). The same test
     * the construct runs each tick.
     */
    public static boolean sweepHits(double[] from, double[] to, double[] boxMin, double[] boxMax, double[] grow) {
        return ProjectileMath.segmentBoxEntry(from[0], from[1], from[2], to[0], to[1], to[2],
                boxMin[0] - grow[0], boxMin[1] - grow[1], boxMin[2] - grow[2],
                boxMax[0] + grow[0], boxMax[1] + grow[1], boxMax[2] + grow[2]) >= 0.0;
    }

    /**
     * Whether a sheet that flew from {@code start} along {@code dir} for its whole {@code range}
     * ever touches the box: the sum of its steps, as a single sweep (the sheet is straight).
     */
    public static boolean pathHits(double[] start, double[] dir, double range, double[] boxMin, double[] boxMax,
                                   double[] grow) {
        double[] end = {start[0] + dir[0] * range, start[1] + dir[1] * range, start[2] + dir[2] * range};
        return sweepHits(start, end, boxMin, boxMax, grow);
    }

    /** Ticks of flight: {@code ceil(range / speed)} (the sheet's {@code remaining} runs out exactly then). */
    public static int travelTicks(double range, double speed) {
        return ProjectileMath.lifeTicksFor(range, speed, 0);
    }

    /** Life of the construct: the flight plus one spare tick so it fizzles at exactly its range. */
    public static int lifeTicks(double range, double speed) {
        return ProjectileMath.lifeTicksFor(range, speed, 1);
    }

    /** Ticks a sheet is visible in total: the flight and its curling tail. */
    public static int onScreenTicks(double range, double speed) {
        return travelTicks(range, speed) + TAIL_TICKS;
    }

    /** Where the sheet is {@code ticks} after it left (clamped to its range), along the path. */
    public static double distanceAfter(double ticks, double range, double speed) {
        if (!(ticks > 0.0)) return 0.0;
        return Math.min(range, ticks * speed);
    }
}
