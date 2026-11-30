package com.avatarbending.core.air;

/**
 * The flight feel on top of Task 10's {@link GliderPhysics} (Air spec §3 "Flight"). Pure; shared by
 * the server's authoritative glide tick and the gliding client's own prediction, so both integrate
 * the exact same curve.
 * <ul>
 *   <li>Steering and the calm sink are GliderPhysics' ("minimal lift by itself").</li>
 *   <li>Updrafts (cliff faces, chasms) LIFT: the glider climbs gently instead of sinking less.</li>
 *   <li>Diving trades height for speed (GliderPhysics); pulling up after a dive trades the stored
 *       speed back for a short climb (a zoom). Pulling up without speed never climbs.</li>
 *   <li>Banking is visual: the glider rolls into a turn in proportion to the turn rate.</li>
 * </ul>
 * Numbers are CONSTANT (canon gives none).
 */
public final class GlideDynamics {
    /** Steady climb in an updraft while not diving, blocks/tick. */
    public static final double UPDRAFT_CLIMB = 0.10;
    /** Dive (0..1 of looking straight down) at which a dive fully overrides the updraft's lift. */
    public static final double UPDRAFT_DIVE_BLEND = 0.25;
    /**
     * Share of the speed above the steady glide speed lost per tick when nothing else acts: the
     * glider keeps its momentum after a dive (and through a turn) instead of snapping back.
     */
    public static final double MOMENTUM_BLEED = 0.05;
    /** Climb rate per unit of excess speed at a full pull-up (blocks/tick per blocks/tick). */
    public static final double ZOOM_LIFT = 1.5;
    /** How fast the vertical speed follows a pull-up. */
    public static final double ZOOM_EASE = 0.4;
    /** Horizontal speed paid per unit of climb while zooming. */
    public static final double ZOOM_COST = 0.5;
    /** A zoom never stalls the glider below this share of glide speed. */
    public static final double ZOOM_MIN_SPEED_SHARE = 0.5;

    /** Bank per degree/tick of turning. */
    public static final float BANK_PER_DEGREE_OF_TURN = 2.5f;
    public static final float MAX_BANK_DEGREES = 35f;
    /** Share of the way to the target bank covered each tick. */
    public static final float BANK_EASE = 0.3f;

    private GlideDynamics() {}

    /** One tick of gliding: {vx, vy, vz} in blocks/tick. */
    public static double[] step(double vx, double vy, double vz, double lookX, double lookY, double lookZ,
                                boolean updraft) {
        double[] n = GliderPhysics.step(vx, vy, vz, lookX, lookY, lookZ, updraft);
        double ly = finite(lookY);
        if (updraft) {
            double y = finite(vy);
            double w = clamp01(clamp01(-ly) / UPDRAFT_DIVE_BLEND);
            double target = UPDRAFT_CLIMB * (1.0 - w) - GliderPhysics.targetSink(true, ly) * w;
            n[1] = y + (target - y) * GliderPhysics.VERTICAL_EASE;
        }
        double prevH = Math.hypot(finite(vx), finite(vz));
        double h = Math.hypot(n[0], n[2]);
        if (prevH > h && h > 1e-6) {               // keep momentum: bleed the excess slowly
            double kept = prevH + (h - prevH) * MOMENTUM_BLEED;
            n[0] *= kept / h;
            n[2] *= kept / h;
            h = kept;
        }
        double pullUp = clamp01(ly);
        double excess = h - GliderPhysics.GLIDE_SPEED;
        if (pullUp > 0.0 && excess > 0.0 && h > 1e-6) { // zoom: stored speed becomes a climb
            double y = finite(vy);
            n[1] = y + (pullUp * excess * ZOOM_LIFT - y) * ZOOM_EASE;
            if (n[1] > 0.0) {
                double paid = Math.max(GliderPhysics.GLIDE_SPEED * ZOOM_MIN_SPEED_SHARE, h - n[1] * ZOOM_COST);
                n[0] *= paid / h;
                n[2] *= paid / h;
            }
        }
        return n;
    }

    /** Target roll in degrees for a turn of {@code yawRate} degrees/tick (positive yaw = turning right). */
    public static float bankTarget(float yawRateDegreesPerTick) {
        if (!Float.isFinite(yawRateDegreesPerTick)) return 0f;
        float bank = yawRateDegreesPerTick * BANK_PER_DEGREE_OF_TURN;
        return Math.max(-MAX_BANK_DEGREES, Math.min(MAX_BANK_DEGREES, bank));
    }

    public static float easeBank(float current, float target) {
        float c = Float.isFinite(current) ? current : 0f;
        float t = Float.isFinite(target) ? target : 0f;
        return c + (t - c) * BANK_EASE;
    }

    private static double clamp01(double v) {
        return Double.isFinite(v) ? Math.max(0.0, Math.min(1.0, v)) : 0.0;
    }

    private static double finite(double v) {
        return Double.isFinite(v) ? v : 0.0;
    }
}
