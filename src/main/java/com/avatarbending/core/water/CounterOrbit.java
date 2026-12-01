package com.avatarbending.core.water;

/**
 * Pure geometry of Phase Change's counter (#13 R): a seized construct is carried once round the
 * bender, drawing in as it turns (Tai Chi's circular receive), before it is pushed back out. No
 * Minecraft types.
 */
public final class CounterOrbit {
    /** How close to the bender's centre the seized water travels. */
    public static final double HOLD_RADIUS = 1.7;
    /** Chest height above the bender's feet where the orbit ends. */
    public static final double HOLD_HEIGHT = 1.1;
    private static final double MIN_START_RADIUS = 0.5;

    private CounterOrbit() {}

    /**
     * Where the construct is at {@code progress} (0..1, clamped) of its sweep: the bearing turns a
     * full circle (eased), the radius settles on {@link #HOLD_RADIUS} over the first third and the
     * height rises or sinks to {@link #HOLD_HEIGHT}.
     *
     * @param cx,cy,cz the bender's feet
     * @param sx,sy,sz where the construct was seized
     * @return {x, y, z}
     */
    public static double[] position(double cx, double cy, double cz, double sx, double sy, double sz,
                                    double progress) {
        double f = Math.max(0, Math.min(1, Double.isNaN(progress) ? 0 : progress));
        double dx = sx - cx, dz = sz - cz;
        double flat = Math.hypot(dx, dz);
        double r0 = Math.max(MIN_START_RADIUS, flat);
        double a0 = flat < 1e-6 ? 0 : Math.atan2(dz, dx);
        double turn = f * f * (3 - 2 * f); // slow catch, fast sweep, slow settle
        double angle = a0 + 2 * Math.PI * turn;
        double r = r0 + (HOLD_RADIUS - r0) * Math.min(1, f * 3);
        double dy = sy - cy;
        return new double[]{cx + r * Math.cos(angle), cy + dy + (HOLD_HEIGHT - dy) * turn, cz + r * Math.sin(angle)};
    }
}
