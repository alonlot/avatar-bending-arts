package com.avatarbending.core.water;

/**
 * Point-in-cone test for Ice Breath's world edits (#10): which blocks the freezing breath reaches.
 * Entities use 1D's {@code Targeting.cone} (with line of sight); blocks use this. Unlike 1D's
 * {@code TargetingMath.inCone}, the apex itself is OUTSIDE (the bender's own head is not frozen)
 * and a zero axis is no cone. Pure: no Minecraft types.
 */
public final class ConeMath {
    private ConeMath() {}

    /**
     * @param ax apex x (likewise ay, az)
     * @param dx axis x, any length, non-zero (likewise dy, dz)
     * @param px the point's x (likewise py, pz)
     * @return true if the point lies strictly beyond the apex, within {@code range}, and within
     *         {@code halfAngleDegrees} of the axis (both bounds inclusive)
     */
    public static boolean inCone(double ax, double ay, double az, double dx, double dy, double dz,
                                 double px, double py, double pz, double range, double halfAngleDegrees) {
        double vx = px - ax, vy = py - ay, vz = pz - az;
        double dist2 = vx * vx + vy * vy + vz * vz;
        double axis = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (!Double.isFinite(dist2) || !Double.isFinite(axis) || !Double.isFinite(range)
                || !Double.isFinite(halfAngleDegrees)) return false;
        if (dist2 < 1e-12 || axis < 1e-12 || dist2 > range * range) return false;
        double cos = (vx * dx + vy * dy + vz * dz) / (Math.sqrt(dist2) * axis);
        return cos >= Math.cos(Math.toRadians(halfAngleDegrees)) - 1e-12;
    }
}
