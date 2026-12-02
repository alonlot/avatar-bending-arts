package com.avatarbending.core.earth;

/**
 * Pure numbers behind Mire's quicksand: how fast it swallows, and the short "free" window that
 * lets a bender who soft-landed in their own patch climb back out. No Minecraft types.
 *
 * <p>Sinking: an entity in the block has its movement multiplied each tick by {@link #STUCK_Y}
 * vertically ({@link #STUCK_XZ} sideways); one tick of gravity is {@link #GRAVITY_STEP}, so it sinks
 * {@code GRAVITY_STEP * STUCK_Y} blocks a tick while it can barely wade sideways.
 *
 * <p>Soft landing: the caster is marked (a synced effect, so the client agrees) for
 * {@link #FREE_TICKS}; the quicksand does not hold a marked entity, and {@link #LIFT_DELAY_TICKS}
 * after the landing they are thrown up and forward ({@link #liftVelocity}) out of the pool.
 */
public final class QuicksandMath {
    private QuicksandMath() {}

    /** Per-tick movement multiplier sideways while inside: a crawl. */
    public static final double STUCK_XZ = 0.3;
    /** Per-tick movement multiplier downward while inside: a quick, sucking sink. */
    public static final double STUCK_Y = 0.6;
    /** One tick of vanilla gravity on a falling creature (0.08 then 0.98 drag). */
    public static final double GRAVITY_STEP = 0.08 * 0.98;

    /** Amplifier of the marker effect on a bender who has just soft-landed. */
    public static final int MARKER_AMPLIFIER = 4;
    /** Ticks the quicksand lets the soft-landed bender go. */
    public static final int FREE_TICKS = 50;
    /** Ticks after the landing before the bender is thrown out (long enough to be seen waist deep). */
    public static final int LIFT_DELAY_TICKS = 8;
    public static final double LIFT_UP = 0.5;
    public static final double LIFT_PUSH = 0.3;

    /** Blocks an entity sinks each tick (gravity only). */
    public static double sinkPerTick() {
        return GRAVITY_STEP * STUCK_Y;
    }

    /** Blocks sunk over {@code ticks} ticks. */
    public static double sinkBlocksIn(int ticks) {
        return sinkPerTick() * Math.max(0, ticks);
    }

    /** Velocity {@code {x, y, z}} of the throw out of the pool, along the horizontal look (zero push if it is degenerate). */
    public static double[] liftVelocity(double lookX, double lookZ) {
        double len = Math.sqrt(lookX * lookX + lookZ * lookZ);
        if (!(len > 1.0E-6) || Double.isNaN(len) || Double.isInfinite(len)) return new double[]{0.0, LIFT_UP, 0.0};
        return new double[]{lookX / len * LIFT_PUSH, LIFT_UP, lookZ / len * LIFT_PUSH};
    }

    /** Highest point (blocks above the start) of a throw with the given upward speed under vanilla gravity. */
    public static double peakHeight(double up) {
        double y = 0, v = up, peak = 0;
        for (int i = 0; i < 200 && (v > 0 || y > 0); i++) {
            y += v;
            peak = Math.max(peak, y);
            v = (v - 0.08) * 0.98;
        }
        return peak;
    }

    /**
     * Horizontal distance covered by the throw before it has come back down to {@code dropBlocks}
     * above the start (air drag 0.91 a tick on the sideways speed).
     */
    public static double reach(double up, double push, double dropBlocks) {
        double y = 0, v = up, x = 0, h = push;
        for (int i = 0; i < 200; i++) {
            y += v;
            x += h;
            v = (v - 0.08) * 0.98;
            h *= 0.91;
            if (v < 0 && y <= dropBlocks) break;
        }
        return x;
    }
}
