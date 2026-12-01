package com.avatarbending.core.air.bending;

/**
 * Concussive Wake's Baguazhang laps (ruling R4B-LAPS): sums the turning of the walking direction
 * while the hold lasts; every full 360 degrees in either direction is a lap. Pure.
 */
public final class LapCounter {
    /** Below this many blocks per sample the bender is standing, not walking. CONSTANT. */
    public static final double MIN_STEP = 0.05;

    private double lastX = Double.NaN, lastZ = Double.NaN, lastHeading = Double.NaN;
    private double turned;
    private int reported;

    /** @return true when this sample completes a new lap (one pulse per lap - spec 9). */
    public boolean sample(double x, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(z)) return false;
        if (!Double.isNaN(lastX)) {
            double dx = x - lastX, dz = z - lastZ;
            if (Math.hypot(dx, dz) >= MIN_STEP) {
                double heading = Math.atan2(dz, dx);
                if (!Double.isNaN(lastHeading)) turned += wrap(heading - lastHeading);
                lastHeading = heading;
            }
        }
        lastX = x;
        lastZ = z;
        int laps = laps();
        if (laps > reported) {
            reported = laps;
            return true;
        }
        return false;
    }

    /** The direction of the last real step (radians, atan2(dz, dx)), or NaN before the first one: where the walker is heading. */
    public double heading() { return lastHeading; }

    public int laps() { return (int) Math.floor(Math.abs(turned) / (2 * Math.PI) + 1e-9); }

    private static double wrap(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }
}
