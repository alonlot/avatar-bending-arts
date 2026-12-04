package com.avatarbending.ability.fire;

/**
 * Numbers and geometry of the flame-shield parry (Iroh redirecting a fireball, show p6 7:21.50-7:22.75),
 * pure arithmetic so JUnit tests it. Catch with the open palm, swing the fire round the body in a wide
 * arc that follows the hand (about 2 body lengths of ribbon, {@link #SWING_TICKS} ticks), punch it back
 * along the look as a blast {@link #SIZE_MULT} times the size and damage.
 *
 * <p>Body-local coordinates are {@code {right, up, forward}} blocks from the feet, as in
 * {@code LightningCurve.toWorld}.
 */
public final class FireRedirectMath {

    /** A deflection shield catches (instead of swallowing) a fire projectile during its first this many ticks. */
    public static final int PARRY_WINDOW_TICKS = 16;
    /** Catch to throw: 0.5 s (the show's swing and punch run 7:21.75 to 7:22.50). */
    public static final int SWING_TICKS = 10;
    /** The returned blast's size and damage relative to what was caught. */
    public static final float SIZE_MULT = 1.3f;
    public static final double BLAST_SPEED = 1.6;
    public static final double BLAST_RANGE = 48.0;
    /** Largest hit radius a projectile may carry ({@code FireProjectileConstruct.Params}). */
    public static final float MAX_HIT_RADIUS = 4.0f;

    /** Radius of the swing round the body's axis, blocks. */
    public static final double ARC_RADIUS = 1.05;
    /** The swing starts at the catching hand (front right) and sweeps round to the front left. */
    public static final double ARC_START_DEG = 60.0;
    public static final double ARC_SWEEP_DEG = 240.0;
    public static final double ARC_BASE_HEIGHT = 1.25;
    public static final double ARC_RISE = 0.45;
    public static final int ARC_SAMPLES = 16;
    /** How much of the arc the ribbon shows behind its head (a comet tail, fraction of the whole arc). */
    public static final double TAIL_FRACTION = 0.7;

    private FireRedirectMath() {}

    /** Whether a shield that is {@code ageTicks} old still parries. */
    public static boolean inParryWindow(int ageTicks) {
        return ageTicks >= 0 && ageTicks < PARRY_WINDOW_TICKS;
    }

    /** The point of the swing at fraction {@code f} (0 = the catch, 1 = the end), body-local. */
    public static double[] arcPoint(double f) {
        double c = Math.max(0.0, Math.min(1.0, f));
        double theta = Math.toRadians(ARC_START_DEG + ARC_SWEEP_DEG * c);
        return new double[] {ARC_RADIUS * Math.sin(theta), ARC_BASE_HEIGHT + ARC_RISE * Math.sin(Math.PI * c),
                ARC_RADIUS * Math.cos(theta)};
    }

    /** Length of the whole swing, blocks. */
    public static double arcLength() {
        double len = 0;
        double[] prev = arcPoint(0);
        for (int i = 1; i <= 64; i++) {
            double[] p = arcPoint(i / 64.0);
            len += Math.sqrt(Math.pow(p[0] - prev[0], 2) + Math.pow(p[1] - prev[1], 2) + Math.pow(p[2] - prev[2], 2));
            prev = p;
        }
        return len;
    }

    /** Head of the swing {@code tick} ticks after the catch (eased: slow start, fast sweep), 0..1. */
    public static double headFraction(int tick) {
        double x = Math.max(0.0, Math.min(1.0, (tick + 1) / (double) SWING_TICKS));
        return x * x * (3.0 - 2.0 * x);
    }

    /** The returned blast's damage ({@code caught} is already through FireDamage.scale). */
    public static float blastDamage(float caught) { return caught * SIZE_MULT; }

    /** The returned blast's hit radius, capped at what a projectile may carry. */
    public static float blastHitRadius(float caught) { return Math.min(MAX_HIT_RADIUS, caught * SIZE_MULT); }

    /** The returned blast's strength: a caught fireball is at least a charged one. */
    public static float blastPower(float caught) { return Math.min(1f, Math.max(0.6f, caught) * SIZE_MULT); }
}
