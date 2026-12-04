package com.avatarbending.core.combat.dodge;

/**
 * Per-tick displacement of each dodge (SPEC 1.6). Pure.
 *
 * <p>The horizontal part is a burst that front-loads its distance (a dodge started three ticks before
 * contact has already moved most of its way) and then settles. The vertical part is the launch speed
 * of the move run through the vanilla gravity step ({@code v = (v - 0.08) * 0.98}), so a body that
 * only gets the launch speed (a client-driven player, a mob) and one that is moved tick by tick
 * (a body outside the world) rise and fall the same way.
 *
 * <ul>
 *   <li>Sidestep: 0.90 block in 5 ticks.</li>
 *   <li>Back-step: 0.98 block in 5 ticks.</li>
 *   <li>Air back-flip: 1.80 blocks back in 5 ticks, with a rise of about 0.5 block (8 ticks in the air).</li>
 *   <li>Air leap: straight up about 4.4 blocks, 22 ticks in the air.</li>
 * </ul>
 */
public final class DodgeMotion {
    public static final double GRAVITY = 0.08;
    public static final double DRAG = 0.98;

    private static final double[] SIDESTEP = {0.56, 0.24, 0.06, 0.03, 0.01};
    private static final double[] BACKSTEP = {0.42, 0.28, 0.14, 0.08, 0.06};
    private static final double[] BACKFLIP = {0.70, 0.45, 0.30, 0.20, 0.15};
    private static final double[] NO_BURST = {};

    private static final double LAUNCH_BACKFLIP = 0.25;
    private static final double LAUNCH_LEAP = 0.85;
    private static final int MAX_AIR = 60;

    private DodgeMotion() {}

    private static double[] profile(DodgeKind kind) {
        return switch (kind) {
            case SIDESTEP_LEFT, SIDESTEP_RIGHT -> SIDESTEP;
            case BACKSTEP -> BACKSTEP;
            case AIR_BACKFLIP -> BACKFLIP;
            case AIR_LEAP -> NO_BURST;
        };
    }

    /** Ticks the horizontal burst lasts (0 for the leap). */
    public static int burstTicks(DodgeKind kind) { return profile(kind).length; }

    /** Horizontal distance covered in {@code tick} (0-based) along the dodge direction; 0 outside the burst. */
    public static double horizontal(DodgeKind kind, int tick) {
        double[] p = profile(kind);
        return tick >= 0 && tick < p.length ? p[tick] : 0.0;
    }

    public static double totalHorizontal(DodgeKind kind) {
        double sum = 0;
        for (double d : profile(kind)) sum += d;
        return sum;
    }

    /** Upward speed given at the start (blocks per tick); 0 for the ground dodges. */
    public static double launchSpeed(DodgeKind kind) {
        return switch (kind) {
            case AIR_BACKFLIP -> LAUNCH_BACKFLIP;
            case AIR_LEAP -> LAUNCH_LEAP;
            default -> 0.0;
        };
    }

    /** Vertical displacement of {@code tick} (0-based) from the launch speed and gravity; 0 for a ground dodge. */
    public static double vertical(DodgeKind kind, int tick) {
        double v = launchSpeed(kind);
        if (v <= 0 || tick < 0) return 0.0;
        for (int i = 0; i < tick; i++) v = (v - GRAVITY) * DRAG;
        return v;
    }

    /** Ticks until the launched body is back at its start height; 0 for a ground dodge. */
    public static int airTicks(DodgeKind kind) {
        if (launchSpeed(kind) <= 0) return 0;
        double y = 0;
        for (int i = 0; i < MAX_AIR; i++) {
            y += vertical(kind, i);
            if (y <= 0) return i + 1;
        }
        return MAX_AIR;
    }

    /** Highest point above the start. */
    public static double peakHeight(DodgeKind kind) {
        double y = 0, peak = 0;
        for (int i = 0, n = airTicks(kind); i < n; i++) {
            y += vertical(kind, i);
            peak = Math.max(peak, y);
        }
        return peak;
    }

    /** Ticks a server that moves the body itself has to drive: the burst and the flight. */
    public static int driveTicks(DodgeKind kind) { return Math.max(burstTicks(kind), airTicks(kind)); }
}
