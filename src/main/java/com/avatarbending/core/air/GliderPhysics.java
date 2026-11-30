package com.avatarbending.core.air;

/**
 * The glider staff's flight model (Air spec §3 "Flight", lines 126-138). Pure; velocities are
 * blocks/tick. Numbers are CONSTANT unless a comment names canon.
 */
public final class GliderPhysics {
    // Launch: "requires a burst of wind - a chi cost"
    public static final float LAUNCH_CHI = 12f;
    public static final double LAUNCH_UP = 0.9;
    public static final double LAUNCH_FORWARD = 0.4;
    /** Ticks after launch during which a stale server-side onGround does not end the glide. */
    public static final int LAUNCH_GRACE_TICKS = 5;

    // Drain: "as long as the bender has the strength to maintain the air currents"
    public static final float BASE_DRAIN_PER_TICK = 0.4f;
    public static final float UPDRAFT_DRAIN_FACTOR = 0.3f;
    public static final float ENCLOSED_DRAIN_FACTOR = 1.75f;
    public static final float MIN_CLOTHING_FACTOR = 0.5f;

    // Flight: "generates only minimal lift by itself"
    public static final double GLIDE_SPEED = 0.55;
    public static final double STEER = 0.15;
    public static final double VERTICAL_EASE = 0.25;
    public static final double CALM_SINK = 0.12;
    public static final double UPDRAFT_SINK = 0.05;
    /**
     * A floor on the calm sink. NOTE (Task 11): this does NOT avoid vanilla's "kicked for floating"
     * check, which zeroes its vertical residual before the 0.03125 test; GliderController resets the
     * vanilla counter instead.
     */
    public static final double MIN_SINK = 0.04;
    public static final double DIVE_SPEED_BONUS = 0.6;
    public static final double DIVE_SINK_BONUS = 0.25;

    // Staff spun overhead (hover) / in front (deflect), lines 152-153
    public static final int HOVER_MAX_TICKS = 40;
    public static final float HOVER_CHI_PER_TICK = 0.5f;
    public static final double DEFLECT_RADIUS = 3.0;
    public static final float DEFLECT_CHI_PER_PROJECTILE = 1.5f;
    public static final double DEFLECT_SPEED_FACTOR = 0.8;

    // Updraft sampling (cliff faces, chasms)
    public static final int UPDRAFT_AIR_BELOW = 4;
    public static final int CLIFF_REACH = 3;
    public static final int OVER_DROP_DEPTH = 16;

    private GliderPhysics() {}

    public static float drainPerTick(boolean updraft, boolean enclosed, float clothingFactor) {
        float drain = BASE_DRAIN_PER_TICK;
        if (updraft) drain *= UPDRAFT_DRAIN_FACTOR;
        if (enclosed) drain *= ENCLOSED_DRAIN_FACTOR;
        float c = Float.isFinite(clothingFactor) ? Math.max(MIN_CLOTHING_FACTOR, Math.min(1f, clothingFactor)) : 1f;
        return drain * c;
    }

    public static double targetSink(boolean updraft, double lookY) {
        double dive = Math.max(0.0, Math.min(1.0, -finite(lookY)));
        return Math.max(MIN_SINK, (updraft ? UPDRAFT_SINK : CALM_SINK) + dive * DIVE_SINK_BONUS);
    }

    /** One tick of gliding: steer toward the horizontal look, ease the vertical toward the sink. */
    public static double[] step(double vx, double vy, double vz, double lookX, double lookY, double lookZ,
                                boolean updraft) {
        vx = finite(vx); vy = finite(vy); vz = finite(vz);
        lookX = finite(lookX); lookY = finite(lookY); lookZ = finite(lookZ);
        double h = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double hx, hz;
        if (h > 1e-6) {
            hx = lookX / h;
            hz = lookZ / h;
        } else {
            double vh = Math.sqrt(vx * vx + vz * vz);
            hx = vh > 1e-6 ? vx / vh : 0.0;
            hz = vh > 1e-6 ? vz / vh : 0.0;
        }
        double dive = Math.max(0.0, Math.min(1.0, -lookY));
        double speed = GLIDE_SPEED * (1.0 + DIVE_SPEED_BONUS * dive);
        double nvx = vx + (hx * speed - vx) * STEER;
        double nvz = vz + (hz * speed - vz) * STEER;
        double nvy = vy + (-targetSink(updraft, lookY) - vy) * VERTICAL_EASE;
        return new double[]{nvx, nvy, nvz};
    }

    public static double[] launchVelocity(double lookX, double lookZ) {
        lookX = finite(lookX);
        lookZ = finite(lookZ);
        double h = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double hx = h > 1e-6 ? lookX / h : 0.0;
        double hz = h > 1e-6 ? lookZ / h : 0.0;
        return new double[]{hx * LAUNCH_FORWARD, LAUNCH_UP, hz * LAUNCH_FORWARD};
    }

    public static boolean inFrontHalf(double lookX, double lookZ, double toX, double toZ) {
        return lookX * toX + lookZ * toZ > 0;
    }

    private static double finite(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }
}
