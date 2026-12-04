package com.avatarbending.core.water;

import com.avatarbending.primitive.ProjectileMath;

import java.util.List;

/**
 * The thrown crescent water blade (round-1 item 03, Katara's cut of the chain): the launched ring of
 * {@code water_rings} flies as a thin crescent instead of a glob. Pure geometry and numbers, no Minecraft types.
 * <ul>
 *   <li>The blade is a ribbon of {@link #POINTS} points on a {@link #ARC_DEGREES} degree arc of radius
 *       {@link #RADIUS}, {@link #WIDTH} wide, convex edge leading (white), the wings trailing behind. The
 *       projectile's position is the middle of the leading edge. {@link #arcPoints} gives the points as offsets
 *       from that position, in the frame {@link #frame} builds from the heading and the {@link #TILT_DEGREES}
 *       roll (a crescent flying flat is a line seen from behind).</li>
 *   <li>It is not hit-scan: {@link #SPEED} blocks a tick (fight-feel spec 1.5-3), {@link #RANGE} blocks.</li>
 *   <li>It cuts: every creature the arc sweeps through is hurt once and it flies on; soft blocks
 *       ({@link #SOFT_VALUES}, the data tag {@code avatarbending:water_cuttable}) it passes are removed within
 *       {@link #EDIT_BUDGET}; anything else solid stops it, and so does a soft block once the budget is spent.</li>
 * </ul>
 */
public final class WaterCrescentRules {
    public static final int POINTS = 8;
    public static final double ARC_DEGREES = 120.0;
    public static final double RADIUS = 1.0;
    public static final double WIDTH = 0.25;
    /** The white leading edge strip. */
    public static final double EDGE_WIDTH = 0.08;
    public static final double TILT_DEGREES = 35.0;
    public static final double SPEED = 2.0;
    public static final double RANGE = 28.0;
    public static final float DAMAGE = 5f;
    public static final float KNOCKBACK = 0.3f;
    /** Most soft blocks one flight may remove. */
    public static final int EDIT_BUDGET = 12;
    /** Extra reach around a creature's box: half the blade's width. */
    public static final double HIT_PAD = WIDTH * 0.5;

    /** What the blade slices (kept in step with {@code data/avatarbending/tags/blocks/water_cuttable.json}). */
    public static final List<String> SOFT_VALUES = List.of(
            "#minecraft:leaves", "#minecraft:wool", "#minecraft:wool_carpets",
            "minecraft:vine", "minecraft:cave_vines", "minecraft:cave_vines_plant",
            "minecraft:weeping_vines", "minecraft:weeping_vines_plant",
            "minecraft:twisting_vines", "minecraft:twisting_vines_plant",
            "minecraft:glow_lichen", "minecraft:hanging_roots", "minecraft:cobweb",
            "minecraft:chain", "minecraft:tripwire");

    private WaterCrescentRules() {}

    /** The blade's distance from wing tip to wing tip (its chord), blocks. */
    public static double chord() { return 2 * RADIUS * Math.sin(Math.toRadians(ARC_DEGREES / 2)); }

    /** How far the wings trail behind the leading tip, blocks. */
    public static double sweepBack() { return RADIUS * (1 - Math.cos(Math.toRadians(ARC_DEGREES / 2))); }

    /**
     * {@code {forward, wing, normal}} unit vectors for a heading: {@code wing} is the direction the arc spreads
     * (the sideways direction rolled {@code tiltDegrees} about the heading), {@code normal} is the plane's normal.
     * A zero heading flies +Z.
     */
    public static double[][] frame(double fx, double fy, double fz, double tiltDegrees) {
        double l = Math.sqrt(fx * fx + fy * fy + fz * fz);
        if (!(l > 1e-9) || !Double.isFinite(l)) { fx = 0; fy = 0; fz = 1; l = 1; }
        double[] f = {fx / l, fy / l, fz / l};
        double[] up0 = Math.abs(f[1]) > 0.95 ? new double[]{1, 0, 0} : new double[]{0, 1, 0};
        double[] right = unit(cross(f, up0));
        double[] up = unit(cross(right, f));
        double c = Math.cos(Math.toRadians(tiltDegrees)), s = Math.sin(Math.toRadians(tiltDegrees));
        double[] wing = {right[0] * c + up[0] * s, right[1] * c + up[1] * s, right[2] * c + up[2] * s};
        return new double[][]{f, wing, unit(cross(f, wing))};
    }

    /** The {@link #POINTS} ribbon points, as offsets from the leading tip, for a heading (default arc and tilt). */
    public static double[][] arcPoints(double fx, double fy, double fz) {
        return arcPoints(fx, fy, fz, TILT_DEGREES, RADIUS, ARC_DEGREES, POINTS);
    }

    public static double[][] arcPoints(double fx, double fy, double fz, double tiltDegrees, double radius,
                                       double arcDegrees, int n) {
        double[][] fr = frame(fx, fy, fz, tiltDegrees);
        int count = Math.max(2, n);
        double[][] out = new double[count][3];
        for (int i = 0; i < count; i++) {
            double a = Math.toRadians((i / (double) (count - 1) - 0.5) * arcDegrees);
            double along = radius * Math.sin(a), back = -radius * (1 - Math.cos(a));
            for (int k = 0; k < 3; k++) out[i][k] = fr[1][k] * along + fr[0][k] * back;
        }
        return out;
    }

    /**
     * The fraction (0..1) along {@code step} at which the swept arc first touches the box (inflated by
     * {@link #HIT_PAD}), or {@link ProjectileMath#MISS}. The arc is tested at its points and at the midpoint of
     * every segment, so a creature standing between two points is not skipped.
     */
    public static double entryFraction(double[][] arc, double[] tip, double[] step, double[] boxMin, double[] boxMax) {
        double best = ProjectileMath.MISS;
        for (int i = 0; i < arc.length; i++) {
            for (int half = 0; half < 2; half++) {
                if (half == 1 && i == arc.length - 1) break;
                double[] p = new double[3];
                for (int k = 0; k < 3; k++) {
                    double o = half == 0 ? arc[i][k] : 0.5 * (arc[i][k] + arc[i + 1][k]);
                    p[k] = tip[k] + o;
                }
                double t = ProjectileMath.segmentBoxEntry(p[0], p[1], p[2], p[0] + step[0], p[1] + step[1], p[2] + step[2],
                        boxMin[0] - HIT_PAD, boxMin[1] - HIT_PAD, boxMin[2] - HIT_PAD,
                        boxMax[0] + HIT_PAD, boxMax[1] + HIT_PAD, boxMax[2] + HIT_PAD);
                if (t >= 0 && (best < 0 || t < best)) best = t;
            }
        }
        return best;
    }

    /** Soft blocks that may still be cut: {@code min(wanted, left)}, never negative. */
    public static int cutsAllowed(int wanted, int budgetLeft) {
        return Math.max(0, Math.min(wanted, budgetLeft));
    }

    /** Ticks a full-range flight lasts. */
    public static int flightTicks() { return (int) Math.ceil(RANGE / SPEED); }

    private static double[] cross(double[] a, double[] b) {
        return new double[]{a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }

    private static double[] unit(double[] v) {
        double l = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        return l < 1e-12 ? new double[]{0, 0, 0} : new double[]{v[0] / l, v[1] / l, v[2] / l};
    }
}
