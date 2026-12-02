package com.avatarbending.core.earth;

/**
 * Pure geometry of the strands of thick mud that stretch between a foot and the ground when a
 * creature drags through it. A strand runs from the lifted foot back to where it was anchored
 * (behind the movement, on the ground), sagging in the middle like a thread of syrup.
 */
public final class MudStrandMath {
    private MudStrandMath() {}

    public static final double MAX_STRETCH = 0.9;
    public static final double SAG = 0.12;

    /**
     * {@code points} positions ({@code {x, y, z}}) of one strand from the foot ({@code i = 0}) to its
     * ground anchor. The anchor trails the foot by {@code -velocity} (clamped to {@link #MAX_STRETCH})
     * on the ground plane {@code groundY}. Returns an empty array when it is not moving.
     */
    public static double[][] strand(double footX, double footY, double footZ, double velX, double velZ,
                                    double groundY, int points) {
        double speed = Math.sqrt(velX * velX + velZ * velZ);
        if (!(speed > 1.0E-4) || points < 2) return new double[0][];
        double stretch = Math.min(MAX_STRETCH, speed * 6.0 + 0.25);
        double ax = footX - velX / speed * stretch;
        double az = footZ - velZ / speed * stretch;
        double[][] out = new double[points][];
        for (int i = 0; i < points; i++) {
            double t = i / (double) (points - 1);
            double y = footY + (groundY - footY) * t - Math.sin(Math.PI * t) * SAG;
            out[i] = new double[]{footX + (ax - footX) * t, Math.max(groundY, y), footZ + (az - footZ) * t};
        }
        return out;
    }
}
