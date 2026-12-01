package com.avatarbending.core.creatures;

/**
 * The winged lemur's glide and flap (creatures spec 3.2). Pure: no Minecraft types, unit-tested.
 *
 * <p>A lemur that is falling spreads its arm membranes: its fall is capped at a slow sink and it
 * drifts forward, so it comes down from a tree or a roof in a long shallow glide and never takes
 * fall damage. It can flap a few times per flight for a short lift, but cannot climb for long: the
 * flaps run out until it touches the ground again.
 */
public final class GlideModel {
    /** Fastest sink while gliding (blocks/tick). */
    public static final double GLIDE_SINK = 0.11;
    /** Falling faster than this (downward speed, blocks/tick) opens the membranes. */
    public static final double OPEN_FALL = 0.06;
    /** Horizontal speed the glide eases toward (blocks/tick). */
    public static final double GLIDE_SPEED = 0.2;
    /** How quickly the horizontal speed eases toward the glide speed per tick. */
    public static final double EASE = 0.12;
    /** Upward speed of one flap (blocks/tick). */
    public static final double FLAP_LIFT = 0.34;
    /** Flaps per flight: a lemur cannot sustain climbing flight. */
    public static final int MAX_FLAPS = 2;
    /** Ticks between two flaps. */
    public static final int FLAP_COOLDOWN = 10;

    private GlideModel() {}

    /** True when an airborne lemur falling at {@code vy} (+y up) opens its membranes. */
    public static boolean opens(boolean airborne, double vy) {
        return airborne && vy < -OPEN_FALL;
    }

    /**
     * One gliding tick.
     *
     * @param yawDeg the lemur's yaw (Minecraft convention: 0 = +z, 90 = -x)
     * @return {vx, vy, vz}: the sink capped at {@link #GLIDE_SINK}, the horizontal velocity eased
     *         toward {@link #GLIDE_SPEED} in the facing direction
     */
    public static double[] step(double vx, double vy, double vz, float yawDeg) {
        double yaw = Math.toRadians(yawDeg);
        double fx = -Math.sin(yaw), fz = Math.cos(yaw);
        double tx = fx * GLIDE_SPEED, tz = fz * GLIDE_SPEED;
        double nx = vx + (tx - vx) * EASE;
        double nz = vz + (tz - vz) * EASE;
        double ny = Math.max(vy, -GLIDE_SINK);
        return new double[]{nx, ny, nz};
    }

    /** The vertical speed after a flap: never less lift than {@link #FLAP_LIFT}. */
    public static double flap(double vy) {
        return Math.max(vy, 0.0) + FLAP_LIFT;
    }

    /** Peak height gained by every flap of one flight from rest, under vanilla gravity (blocks). */
    public static double maxClimb(double gravity, double drag) {
        double total = 0;
        for (int i = 0; i < MAX_FLAPS; i++) {
            double v = FLAP_LIFT;
            double h = 0;
            while (v > 0) {
                h += v;
                v = (v - gravity) * drag;
            }
            total += h;
        }
        return total;
    }
}
