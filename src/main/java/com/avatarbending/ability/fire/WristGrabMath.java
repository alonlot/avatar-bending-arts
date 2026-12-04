package com.avatarbending.ability.fire;

/**
 * Pure maths of the wrist-grab deflection (Iroh vs Azula, show part4_2 8:17-8:21): a bender in the lightning
 * redirection stance within {@link #REACH} blocks of a caster who starts a bolt at them seizes the caster's
 * wrist and forces the arm up, so the bolt leaves {@link #DEFLECT_DEGREES} degrees upward instead of at them.
 * Vectors are {@code double[3]}.
 */
public final class WristGrabMath {

    /** The stance user must be this close to the caster (blocks): close enough to reach the wrist. */
    public static final double REACH = 3.0;
    /** The bolt must be aimed within this angle of the stance user to count as "at them" (degrees). */
    public static final double AIM_CONE_DEGREES = 40.0;
    /** How far the grabbed arm turns the bolt upward (degrees). */
    public static final double DEFLECT_DEGREES = 60.0;
    /** A stance user can grab once per stance (it is a counter, not a permanent shield). */
    public static final int GRABS_PER_STANCE = 1;

    private WristGrabMath() {}

    /** Whether a bolt leaving along {@code dir} from {@code from} is aimed at {@code target} (within the cone). */
    public static boolean aimedAt(double[] dir, double[] from, double[] target) {
        double[] to = {target[0] - from[0], target[1] - from[1], target[2] - from[2]};
        double dl = len(dir), tl = len(to);
        if (dl < 1e-9) return false;
        if (tl < 1e-9) return true;
        double cos = (dir[0] * to[0] + dir[1] * to[1] + dir[2] * to[2]) / (dl * tl);
        return cos >= Math.cos(Math.toRadians(AIM_CONE_DEGREES));
    }

    /**
     * {@code dir} turned {@code degrees} upward about the horizontal axis across it (the arm forced up). A
     * direction already straight up or down is returned straight up.
     */
    public static double[] raise(double[] dir, double degrees) {
        double l = len(dir);
        if (l < 1e-9) return new double[] {0, 1, 0};
        double[] d = {dir[0] / l, dir[1] / l, dir[2] / l};
        double horiz = Math.sqrt(d[0] * d[0] + d[2] * d[2]);
        if (horiz < 1e-6) return new double[] {0, 1, 0};
        double pitch = Math.atan2(d[1], horiz) + Math.toRadians(degrees);
        pitch = Math.min(pitch, Math.toRadians(89.0));
        double ch = Math.cos(pitch);
        return new double[] {d[0] / horiz * ch, Math.sin(pitch), d[2] / horiz * ch};
    }

    private static double len(double[] v) { return Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]); }
}
