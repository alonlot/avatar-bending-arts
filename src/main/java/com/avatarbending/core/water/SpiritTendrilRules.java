package com.avatarbending.core.water;

import java.util.Random;

/**
 * The Ocean Spirit's tendril (show p4_2 4:18-4:33, gap list round 2 item 16): when Tui or La is harmed, a dark blue
 * tube of water rises from the nearest water within {@link #RANGE} blocks of the offender, wraps them for
 * {@link #WRAP_TICKS} and pulls them {@link #PULL_MIN} to {@link #PULL_MAX} blocks toward the water. Pure numbers and
 * geometry, no Minecraft types. The body is {@link #BODY_RGB} with the shade {@link #SHADE_RGB}, covered in
 * {@link #SPOTS_MIN} to {@link #SPOTS_MAX} glowing {@link #SPOT_RGB} blotches of {@link #SPOT_MIN} to {@link #SPOT_MAX}
 * blocks.
 */
public final class SpiritTendrilRules {
    /** Farthest water the tendril may rise from, blocks (horizontal). */
    public static final double RANGE = 16.0;
    /** Vertical window of the water search relative to the offender's feet. */
    public static final int SEARCH_BELOW = 8;
    public static final int SEARCH_ABOVE = 4;
    /** Tube radius at the root; it tapers to {@link #COIL_RADIUS} round the offender. */
    public static final double TUBE_RADIUS = 0.8;
    public static final double COIL_RADIUS = 0.28;
    /** Radius of the helix the tendril winds round the offender, blocks. */
    public static final double WRAP_RADIUS = 0.8;

    /** Ticks the tendril rises and reaches over, holds the wrap (1.5 s), pulls, then lets go and sinks. */
    public static final int RISE_TICKS = 12;
    public static final int WRAP_TICKS = 30;
    public static final int PULL_TICKS = 14;
    public static final int WITHDRAW_TICKS = 10;

    public static final double PULL_MIN = 4.0;
    public static final double PULL_MAX = 6.0;

    public static final int SPOTS_MIN = 8;
    public static final int SPOTS_MAX = 12;
    public static final double SPOT_MIN = 0.3;
    public static final double SPOT_MAX = 0.6;

    /** Show colours: body #1659cb, shade #072e8c, glowing spots #83cfea. */
    public static final int BODY_RGB = 0x1659cb;
    public static final int SHADE_RGB = 0x072e8c;
    public static final int SPOT_RGB = 0x83cfea;

    /** The share of the tube drawn as coils round the offender (the rest is the arch from the water). */
    public static final double COIL_SHARE = 0.4;

    public enum Phase { RISE, WRAP, PULL, WITHDRAW, DONE }

    private SpiritTendrilRules() {}

    public static int lifeTicks() { return RISE_TICKS + WRAP_TICKS + PULL_TICKS + WITHDRAW_TICKS; }

    /** The phase {@code age} ticks after the tendril was raised. */
    public static Phase phaseAt(double age) {
        if (age < RISE_TICKS) return Phase.RISE;
        if (age < RISE_TICKS + WRAP_TICKS) return Phase.WRAP;
        if (age < RISE_TICKS + WRAP_TICKS + PULL_TICKS) return Phase.PULL;
        if (age < lifeTicks()) return Phase.WITHDRAW;
        return Phase.DONE;
    }

    /** Creative and spectator players are never grabbed. */
    public static boolean draggable(boolean creative, boolean spectator) { return !creative && !spectator; }

    /** Whether water {@code distance} blocks away (horizontal) is within reach. */
    public static boolean inRange(double distance) { return Double.isFinite(distance) && distance >= 0 && distance <= RANGE; }

    /**
     * How far the offender is pulled, blocks: enough to reach the water and a little into it, never under
     * {@link #PULL_MIN} nor over {@link #PULL_MAX}.
     */
    public static double pullDistance(double distanceToWater) {
        double d = Double.isFinite(distanceToWater) ? distanceToWater : 0;
        return Math.max(PULL_MIN, Math.min(PULL_MAX, d + 1.5));
    }

    /** Unit horizontal direction {x, z} from the offender toward the water at offset (dx, dz); +z when they coincide. */
    public static double[] pullDirection(double dx, double dz) {
        double l = Math.hypot(dx, dz);
        return l < 1e-6 ? new double[]{0, 1} : new double[]{dx / l, dz / l};
    }

    /** How far the tendril has reached, 0 to 1: it rises over {@link #RISE_TICKS}, holds, then sinks. */
    public static double reach(double age) {
        if (age <= 0) return 0;
        if (age < RISE_TICKS) {
            double t = age / RISE_TICKS;
            return 1 - Math.pow(1 - t, 2.4);
        }
        double sinkStart = lifeTicks() - WITHDRAW_TICKS;
        if (age < sinkStart) return 1;
        double t = Math.min(1.0, (age - sinkStart) / WITHDRAW_TICKS);
        return 1 - t * t;
    }

    /** Tube radius at {@code s} (0 at the water, 1 at the tip): the root radius tapering to the coil radius. */
    public static double radiusAt(double s) {
        double t = Math.max(0, Math.min(1, s));
        double k = t * t * (3 - 2 * t);
        return TUBE_RADIUS + (COIL_RADIUS - TUBE_RADIUS) * k;
    }

    /**
     * The tube's centre line, {@code n} points from the water (origin) to the tip at {@code reach} of its length, to the
     * offender whose feet are at {@code (tx, ty, tz)} from the origin. The first {@code 1 - COIL_SHARE} of the way
     * is an arch that rises out of the water and comes down over the offender's head; the rest winds two
     * turns down the offender's body at {@link #WRAP_RADIUS}. {@code spin} (radians) turns the coils.
     */
    public static double[][] spine(double tx, double ty, double tz, double reach, int n, double spin) {
        double horiz = Math.hypot(tx, tz);
        double h = Math.max(2.4, Math.min(5.0, 1.8 + 0.5 * horiz));
        double top = ty + 2.3;
        double[] p0 = {0, -0.3, 0};
        double[] p1 = {0, h, 0};
        double[] p2 = {tx * 0.75, Math.max(h, top + 0.6), tz * 0.75};
        double[] p3 = {tx, top, tz};
        double arch = 1 - COIL_SHARE;
        double[][] out = new double[n][];
        double a0 = Math.atan2(-tz, -tx); // the coil starts on the side facing the water
        for (int i = 0; i < n; i++) {
            double s = n == 1 ? 0 : reach * i / (n - 1);
            if (s <= arch) {
                double u = s / arch, v = 1 - u;
                out[i] = new double[]{
                        v * v * v * p0[0] + 3 * v * v * u * p1[0] + 3 * v * u * u * p2[0] + u * u * u * p3[0],
                        v * v * v * p0[1] + 3 * v * v * u * p1[1] + 3 * v * u * u * p2[1] + u * u * u * p3[1],
                        v * v * v * p0[2] + 3 * v * v * u * p1[2] + 3 * v * u * u * p2[2] + u * u * u * p3[2]};
            } else {
                double w = (s - arch) / COIL_SHARE;
                double ang = a0 + spin + 2 * Math.PI * 2.0 * w;
                double r = WRAP_RADIUS * Math.min(1.0, w * 5.0);
                double y = top - (top - (ty + 0.25)) * w;
                out[i] = new double[]{tx + r * Math.cos(ang), y, tz + r * Math.sin(ang)};
            }
        }
        return out;
    }

    /** Number of glowing spots for a tendril with this seed: {@link #SPOTS_MIN} to {@link #SPOTS_MAX}. */
    public static int spotCount(long seed) {
        return SPOTS_MIN + new Random(seed * 7919L + 13).nextInt(SPOTS_MAX - SPOTS_MIN + 1);
    }

    /** Spot {@code i}: {@code {s along the tube 0.05..0.95, angle round it, size in blocks}}. */
    public static double[] spot(long seed, int i) {
        Random r = new Random(seed * 104729L + i * 31L + 5);
        double s = 0.05 + 0.9 * ((i + r.nextDouble() * 0.8) / Math.max(1, spotCount(seed)));
        return new double[]{Math.min(0.95, s), r.nextDouble() * 2 * Math.PI, SPOT_MIN + (SPOT_MAX - SPOT_MIN) * r.nextDouble()};
    }

    /** Tube colour at lighting {@code l} in 0..1: the shade at 0, the body at 1. */
    public static int colourAt(double l) {
        double x = Math.max(0.0, Math.min(1.0, l));
        int r = (int) Math.round(((SHADE_RGB >> 16) & 255) * (1 - x) + ((BODY_RGB >> 16) & 255) * x);
        int g = (int) Math.round(((SHADE_RGB >> 8) & 255) * (1 - x) + ((BODY_RGB >> 8) & 255) * x);
        int b = (int) Math.round((SHADE_RGB & 255) * (1 - x) + (BODY_RGB & 255) * x);
        return (r << 16) | (g << 8) | b;
    }
}
