package com.avatarbending.core.air.bending;

/** The spout's height controller: climb toward the target height, hover there, sink back if above. Pure. CONSTANTs. */
public final class HoverMath {
    public static final double MAX_RISE = 0.35;
    public static final double MAX_SINK = 0.25;
    public static final double GAIN = 0.2;

    private HoverMath() {}

    /** Vertical speed (blocks/tick) to set at {@code y} when hovering at {@code target}. */
    public static double verticalSpeed(double y, double target) {
        if (!Double.isFinite(y) || !Double.isFinite(target)) return 0.0;
        double v = (target - y) * GAIN;
        if (Math.abs(target - y) < 0.05) return 0.0;
        return Math.max(-MAX_SINK, Math.min(MAX_RISE, v));
    }
}
