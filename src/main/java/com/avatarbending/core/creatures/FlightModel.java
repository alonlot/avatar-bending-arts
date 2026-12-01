package com.avatarbending.core.creatures;

/**
 * Ridden flight physics of a flying mount (creatures spec 3.1, ruling C-3). Pure: no Minecraft
 * types, unit-tested. One call per tick turns the rider's input and look into the mount's new
 * velocity (blocks per tick).
 *
 * <p>Feel: a big, heavy, calm animal. Velocity eases toward a target instead of snapping to it
 * (a ten-ton bison does not stop on a coin). Forward input cruises in the look direction and the
 * look pitch climbs or dives; jump climbs straight up; the descend key sinks; no input hovers with
 * a slow sinking glide, so a released bison drifts down and lands rather than hanging in the sky.
 */
public final class FlightModel {

    /** Tunables of one species. */
    public record Params(double cruise, double backward, double strafe, double climb, double sink,
                         double hoverSink, double horizontalEase, double verticalEase,
                         double maxDiveSpeed) {
        public static final Params FLYING_BISON =
                new Params(0.62, 0.22, 0.18, 0.38, 0.34, 0.035, 0.07, 0.12, 0.9);
        /**
         * A swimming mount (the eel hound) in water: the same model with a NEGATIVE hover sink,
         * so with no input it floats up to the surface; a quick, agile swimmer.
         */
        public static final Params EEL_HOUND_SWIM =
                new Params(0.75, 0.2, 0.15, 0.3, 0.35, -0.04, 0.1, 0.14, 0.6);
    }

    /** Rider input: forward/strafe in [-1, 1] (vanilla zza/xxa), and the two vertical keys. */
    public record Input(float forward, float strafe, boolean ascend, boolean descend) {
        public static final Input NONE = new Input(0f, 0f, false, false);
    }

    private FlightModel() {}

    /**
     * The next velocity.
     *
     * @param vx,vy,vz current velocity (blocks/tick, +y up)
     * @param yawDeg   the mount's yaw (Minecraft convention: 0 = +z, 90 = -x)
     * @param pitchDeg the rider's look pitch (Minecraft convention: negative = looking up)
     * @return {vx, vy, vz}
     */
    public static double[] step(double vx, double vy, double vz, Input in, float yawDeg,
                                float pitchDeg, Params p) {
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);     // forward unit vector
        double rx = Math.cos(yaw), rz = Math.sin(yaw);      // the mount's left (vanilla xxa > 0)
        double forward = clamp(in.forward(), -1, 1);
        double strafe = clamp(in.strafe(), -1, 1);
        double pitch = Math.toRadians(clamp(pitchDeg, -89, 89));

        double speed = forward >= 0 ? forward * p.cruise() : forward * p.backward();
        // Looking up or down tilts the cruise: a little of the speed goes into climb or dive.
        double horizontal = forward > 0 ? speed * Math.cos(pitch) : speed;
        double tx = fx * horizontal + rx * strafe * p.strafe();
        double tz = fz * horizontal + rz * strafe * p.strafe();

        double ty;
        if (in.ascend() && !in.descend()) {
            ty = p.climb();
        } else if (in.descend() && !in.ascend()) {
            ty = -p.sink();
        } else if (forward > 0) {
            ty = -Math.sin(pitch) * speed;
            ty = Math.max(-p.maxDiveSpeed(), Math.min(p.climb(), ty));
            if (Math.abs(ty) < p.hoverSink()) ty = -p.hoverSink();
        } else {
            ty = -p.hoverSink();
        }

        double nx = vx + (tx - vx) * p.horizontalEase();
        double nz = vz + (tz - vz) * p.horizontalEase();
        double ny = vy + (ty - vy) * p.verticalEase();
        return new double[] {nx, ny, nz};
    }

    /** True when the mount, airborne, should touch down: it reached the ground while not climbing. */
    public static boolean shouldLand(boolean onGround, double vy, Input in) {
        return onGround && vy <= 0.01 && !in.ascend();
    }

    private static double clamp(double v, double lo, double hi) {
        return v < lo ? lo : v > hi ? hi : v;
    }
}
