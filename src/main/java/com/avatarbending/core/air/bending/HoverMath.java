package com.avatarbending.core.air.bending;

import com.avatarbending.primitive.TargetingMath.Vec;

/**
 * Hover and ride controllers of the air mobility techniques. Pure. CONSTANTs.
 * {@link #verticalSpeed}: the spout's height controller - climb toward the target height, hover
 * there, sink back if above. {@link #ballSpeed} / {@link #steer}: the air scooter's ball.
 */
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

    /** The air scooter's held ball: climb toward {@code target} (at most 0.2 blocks/tick), hold there. */
    public static double ballSpeed(double y, double target) {
        if (!Double.isFinite(y) || !Double.isFinite(target)) return 0.0;
        double d = target - y;
        if (Math.abs(d) < 0.03) return 0.0;
        return Math.max(-0.2, Math.min(0.2, d * 0.3));
    }

    /**
     * The horizontal velocity a ridden ball wants for the rider's strafe/forward impulses at
     * {@code yaw} (vanilla's input rotation: yaw 0 forward is +Z, strafe left +X), capped at
     * {@code speed} so a diagonal is no faster.
     */
    public static Vec steer(float strafe, float forward, float yaw, double speed) {
        double s = Float.isFinite(strafe) ? strafe : 0, f = Float.isFinite(forward) ? forward : 0;
        double len = Math.sqrt(s * s + f * f);
        if (len < 1e-4 || !Double.isFinite(speed)) return Vec.ZERO;
        if (len > 1) {
            s /= len;
            f /= len;
        }
        double rad = Math.toRadians(yaw);
        double sin = Math.sin(rad), cos = Math.cos(rad);
        return new Vec((s * cos - f * sin) * speed, 0, (f * cos + s * sin) * speed);
    }
}
