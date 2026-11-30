package com.avatarbending.core.water;

/**
 * Where a held mass of water hangs, pure (no Minecraft types): "hold it orbiting the lead hand".
 * The mass hovers just beside the lead hand at chest height - about 0.7 blocks out from the lead
 * shoulder, a little forward and to that side - and drifts slowly round a small loop there while
 * bobbing, so it reads as water being held, not a projectile parked ahead of the bender.
 *
 * <p>Both sides use it: the server places the entity from it every tick, and the client renders
 * the body from the owner's INTERPOLATED position and yaw with the same maths, so the mass stays
 * glued to the hand between server updates.
 *
 * <p>Axes are Minecraft's: yaw in degrees, yaw 0 looks along +Z, forward = (-sin yaw, 0, cos yaw),
 * the bender's right = (-cos yaw, 0, -sin yaw). Offsets are from the bender's feet.
 */
public final class HeldMassOrbit {
    /** Height of the mass's centre above the feet (a standing bender's chest). */
    public static final double CHEST_HEIGHT = 1.15;
    /** The lead shoulder: this far to the lead side of the body axis, this high. */
    public static final double SHOULDER_SIDE = 0.35;
    public static final double SHOULDER_HEIGHT = 1.4;
    /** The hover anchor before the body radius pushes it out: to the lead side and forward. */
    public static final double ANCHOR_SIDE = 0.6;
    public static final double ANCHOR_FORWARD = 0.55;
    /** The slow loop the mass drifts round the anchor, and its bob. */
    public static final double ORBIT_RADIUS = 0.12;
    public static final double ORBIT_RAD_PER_TICK = 0.09;
    public static final double BOB_HEIGHT = 0.06;
    public static final double BOB_RAD_PER_TICK = 0.13;

    private HeldMassOrbit() {}

    /** The visible body's radius for a construct size (blocks): {@code 0.3 * size}, finite, >= 0.05. */
    public static double bodyRadius(float size) {
        double s = Float.isFinite(size) ? size : 1.0;
        return Math.max(0.05, 0.3 * s);
    }

    /**
     * The mass's centre as an offset {x, y, z} from the bender's feet.
     *
     * @param yawDegrees  the bender's look yaw
     * @param leadIsRight true when the lead (main) hand is the right one
     * @param ticks       the mass's age in ticks (fractional on the client)
     * @param bodyRadius  {@link #bodyRadius}: a bigger mass hangs a little further out so it never
     *                    swallows the bender
     */
    public static double[] centre(double yawDegrees, boolean leadIsRight, double ticks, double bodyRadius) {
        double yaw = Math.toRadians(Double.isFinite(yawDegrees) ? yawDegrees : 0.0);
        double t = Double.isFinite(ticks) ? ticks : 0.0;
        double r = Double.isFinite(bodyRadius) ? Math.max(0.0, Math.min(2.0, bodyRadius)) : 0.3;
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double rx = -Math.cos(yaw), rz = -Math.sin(yaw);
        double sideSign = leadIsRight ? 1.0 : -1.0;
        double a = t * ORBIT_RAD_PER_TICK;
        double side = sideSign * (ANCHOR_SIDE + 0.3 * r + ORBIT_RADIUS * Math.cos(a));
        double forward = ANCHOR_FORWARD + 0.45 * r + ORBIT_RADIUS * Math.sin(a);
        double up = CHEST_HEIGHT + BOB_HEIGHT * Math.sin(t * BOB_RAD_PER_TICK);
        return new double[] {rx * side + fx * forward, up, rz * side + fz * forward};
    }

    /** The lead shoulder as an offset {x, y, z} from the feet (what "beside the hand" is measured from). */
    public static double[] leadShoulder(double yawDegrees, boolean leadIsRight) {
        double yaw = Math.toRadians(Double.isFinite(yawDegrees) ? yawDegrees : 0.0);
        double side = (leadIsRight ? 1.0 : -1.0) * SHOULDER_SIDE;
        return new double[] {-Math.cos(yaw) * side, SHOULDER_HEIGHT, -Math.sin(yaw) * side};
    }
}
