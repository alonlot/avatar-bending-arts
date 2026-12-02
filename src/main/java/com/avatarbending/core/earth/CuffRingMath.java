package com.avatarbending.core.earth;

/**
 * Pure geometry and timing of the rock cuffs (Slab Shackles, tap): one ring of rock round each ankle
 * that rises out of the ground standing open and then snaps shut. The renderer and the server effects
 * read the same numbers. No Minecraft types.
 */
public final class CuffRingMath {
    /** The cuffs are drawn this much bigger than the first pass (they read as crumbs at recorder distance). */
    public static final double SCALE = 1.5;
    /** Rock pieces in one ankle ring. */
    public static final int SEGMENTS = 8;
    /** Outer radius of one ankle ring, blocks (unscaled 0.2). */
    public static final double RING_RADIUS = 0.2 * SCALE;
    /** Height of the ring's wall, blocks (unscaled 0.3). */
    public static final double RING_HEIGHT = 0.4 * SCALE;
    /** Thickness of the ring's wall, blocks (unscaled 0.09). */
    public static final double RING_THICK = 0.09 * SCALE;
    /** How far wider than shut the ring stands while it is open. */
    public static final double OPEN_EXTRA = 0.8;
    /** Ticks the ring takes to rise out of the ground. */
    public static final int RISE_TICKS = 3;
    /** Ticks the ring takes to close, ending on the snap tick. */
    public static final int CLOSE_TICKS = 3;

    private CuffRingMath() {}

    /** Sideways offset of each ankle from the body centre for a creature {@code width} wide. */
    public static double ankleOffset(double width) {
        double w = Double.isFinite(width) && width > 0 ? width : 0.6;
        return Math.max(0.12, 0.28 * w);
    }

    /** 0..1 progress of the rise out of the ground at {@code age} ticks. */
    public static double rise(double age) {
        return clamp01(age / RISE_TICKS);
    }

    /**
     * Radius multiplier at {@code age} ticks: {@code 1 + OPEN_EXTRA} while the ring stands open, falling
     * to exactly 1 on {@code snapTick} and staying there.
     */
    public static double openness(double age, int snapTick) {
        double closeStart = snapTick - CLOSE_TICKS;
        double k = clamp01((age - closeStart) / CLOSE_TICKS);
        return 1.0 + OPEN_EXTRA * (1.0 - k);
    }

    /** Angle (radians) of ring segment {@code i} of {@code n}. */
    public static double angle(int i, int n) {
        return (Math.PI * 2.0 * i) / Math.max(3, n);
    }

    /** Tangential length of a ring segment on a ring of {@code radius} with {@code n} pieces (a little overlap). */
    public static double segmentLength(double radius, int n) {
        return 2.0 * radius * Math.tan(Math.PI / Math.max(3, n)) * 1.12;
    }

    private static double clamp01(double v) {
        return Double.isFinite(v) ? Math.max(0.0, Math.min(1.0, v)) : 0.0;
    }
}
