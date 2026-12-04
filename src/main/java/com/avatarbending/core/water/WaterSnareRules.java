package com.avatarbending.core.water;

/**
 * Pakku's snare ring (round-2 item 01): a hold of Water Rings aimed at a creature puts one big tilted ring round the
 * TARGET. It holds the target (slowed, unable to leave the ring) for {@link #HOLD_TICKS}, then - on a tap of L or when
 * the time is up - tightens over {@link #CLOSE_TICKS} to {@link #CLOSE_RADIUS} and knocks the target down. Pure
 * numbers and geometry, no Minecraft types.
 */
public final class WaterSnareRules {
    /** Farthest creature a hold may aim at, blocks. */
    public static final double RANGE = 12.0;
    /** The ring's radius while it holds (spec 2.5 to 3). */
    public static final double RADIUS = 2.75;
    /** The tube's thickness (its diameter), blocks: a round section, not a ribbon. */
    public static final double TUBE_THICKNESS = 0.45;
    /** The ring's tilt off the horizontal, degrees (the show: 30 to 60). */
    public static final double TILT_DEGREES = 40.0;
    /** One full gyroscope precession, ticks (1.2 s). */
    public static final int PRECESSION_TICKS = 24;
    /** Ticks the ring grows from nothing to full size. */
    public static final int GROW_TICKS = 6;
    /** Ticks it holds before it closes by itself (4.5 s). */
    public static final int HOLD_TICKS = 90;
    /** Ticks it takes to tighten (0.4 s) and the radius it tightens to. */
    public static final int CLOSE_TICKS = 8;
    public static final double CLOSE_RADIUS = 0.6;
    /** Slowness IV while held (amplifier 3). */
    public static final int HOLD_SLOWNESS = 3;
    /** Slowness IV for 2 s after the knockdown. */
    public static final int DOWN_SLOWNESS_TICKS = 40;
    public static final float CLOSE_DAMAGE = 6f;
    public static final double KNOCKDOWN_PUSH = 0.9;
    /** The hop the knockdown throws the target into before it falls. */
    public static final double KNOCKDOWN_LIFT = 0.25;
    /** The ring's centre rides this high above the target's feet. */
    public static final double CENTRE_HEIGHT = 1.1;
    /** How far inside the ring a held creature may wander (its box must stay in the tube). */
    public static final double CONFINE_MARGIN = 0.6;

    /** Shade, body and highlight of the glossy tube (the show: #5481b9, #abcbe8 to #c3def1, #d5ebf6). */
    public static final int SHADE_RGB = 0x5481b9;
    public static final int BODY_LOW_RGB = 0xabcbe8;
    public static final int BODY_HIGH_RGB = 0xc3def1;
    public static final int HIGHLIGHT_RGB = 0xd5ebf6;

    private WaterSnareRules() {}

    /** Ring radius {@code age} ticks after spawn, {@code closeAge} ticks after the closing began (-1 while holding). */
    public static double radiusAt(double age, double closeAge) {
        double grow = Math.min(1.0, Math.max(0.0, age / GROW_TICKS));
        double full = RADIUS * (1 - Math.pow(1 - grow, 3));
        if (closeAge < 0) return full;
        double t = Math.min(1.0, closeAge / CLOSE_TICKS);
        double e = t * t; // accelerating: it snaps shut
        return full + (CLOSE_RADIUS - full) * e;
    }

    /** True when the ring has finished tightening. */
    public static boolean closed(double closeAge) { return closeAge >= CLOSE_TICKS; }

    /** The ring's plane normal {@code {x, y, z}} at {@code age}: tilted {@link #TILT_DEGREES}, precessing once per {@link #PRECESSION_TICKS}. */
    public static double[] normalAt(double age) {
        double phi = 2 * Math.PI * age / PRECESSION_TICKS;
        double t = Math.toRadians(TILT_DEGREES);
        return new double[]{Math.sin(t) * Math.cos(phi), Math.cos(t), Math.sin(t) * Math.sin(phi)};
    }

    /** Angle between the ring's normal and straight up, degrees. */
    public static double tiltOf(double[] normal) {
        double l = Math.sqrt(normal[0] * normal[0] + normal[1] * normal[1] + normal[2] * normal[2]);
        return l < 1e-9 ? 0 : Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, normal[1] / l))));
    }

    /**
     * Keeps a held creature inside the ring: the horizontal offset {@code (dx, dz)} from the ring's centre is pulled
     * back to at most {@code radius - CONFINE_MARGIN}. Returns the corrected {@code {dx, dz}}.
     */
    public static double[] confine(double dx, double dz, double radius) {
        double max = Math.max(0.0, radius - CONFINE_MARGIN);
        double d = Math.hypot(dx, dz);
        if (d <= max || d < 1e-9) return new double[]{dx, dz};
        double k = max / d;
        return new double[]{dx * k, dz * k};
    }

    /** Whether a hold aimed at a creature {@code distance} blocks away may snare it. */
    public static boolean inRange(double distance) { return Double.isFinite(distance) && distance >= 0 && distance <= RANGE; }

    /** Ticks of life a snare needs: grow, hold, close and a beat for the splash. */
    public static int lifeTicks() { return HOLD_TICKS + CLOSE_TICKS + 12; }

    /** Tube colour at a lighting value {@code l} in 0..1 (0 the shade, 1 the highlight): shade, body, highlight. */
    public static int colourAt(double l) {
        double x = Math.max(0.0, Math.min(1.0, l));
        if (x < 0.4) return lerp(SHADE_RGB, BODY_LOW_RGB, x / 0.4);
        if (x < 0.8) return lerp(BODY_LOW_RGB, BODY_HIGH_RGB, (x - 0.4) / 0.4);
        return lerp(BODY_HIGH_RGB, HIGHLIGHT_RGB, (x - 0.8) / 0.2);
    }

    private static int lerp(int a, int b, double t) {
        int r = (int) Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = (int) Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }
}
