package com.avatarbending.core.water;

/**
 * Bloodbending's numbers (#16, water spec section 2.3, D3, P-7). Pure: no Minecraft types.
 *
 * <p>"A waterbender of similar or greater skill can break the hold": only MASTER-tier waterbending
 * players resist, and for them the hold lasts only the struggle-free window. The full-moon gate
 * and the server flag are decided in {@link WaterCastRules}, before any of this runs.
 */
public final class BloodbendingRules {
    public static final int BASE_HOLD_TICKS = 60;
    public static final int CHARGED_EXTRA_TICKS = 60;
    public static final int RESIST_WINDOW_TICKS = 10;
    /** The marionette forces a strike this often (ticks). */
    public static final int STRIKE_INTERVAL_TICKS = 20;
    /** The hold drags its victim to this point in front of the bender (blocks) ... */
    public static final double HOLD_DISTANCE = 4.0;
    /** ... lifted this high above the bender's eye line. */
    public static final double LIFT = 0.6;
    /** Most speed (blocks per tick) the grip moves a body. */
    public static final double MAX_PULL = 0.8;
    /** Fraction of the remaining gap closed each tick. */
    public static final double PULL_GAIN = 0.35;
    /** The puppet walks this fast along the bender's gaze (blocks per tick). */
    public static final double MARIONETTE_WALK = 0.2;
    /** The grip breaks if the victim gets this far from the bender. */
    public static final double BREAK_DISTANCE = 24.0;
    /** The bender's claws are held (loop pose) from this tick of the grip until it ends. */
    public static final int POSE_HOLD_TICK = 22;
    /** "Twitch": the body jerks every this many ticks (rigid and abrupt, never flowing). */
    public static final int TWITCH_PERIOD_TICKS = 6;

    private BloodbendingRules() {}

    public static boolean resists(boolean targetIsPlayer, boolean targetIsWaterBender, boolean targetIsMaster) {
        return targetIsPlayer && targetIsWaterBender && targetIsMaster;
    }

    public static int holdTicks(float charge, boolean resists) {
        float c = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        int ticks = BASE_HOLD_TICKS + Math.round(CHARGED_EXTRA_TICKS * c);
        return resists ? Math.min(ticks, RESIST_WINDOW_TICKS) : ticks;
    }

    /**
     * One tick of the hold's pull toward the anchor: {@link #PULL_GAIN} of the gap, at most
     * {@link #MAX_PULL} long. The caller sets this as the body's velocity every tick, which replaces
     * gravity, so at the anchor the body hangs still. Returns {x, y, z}.
     */
    public static double[] pull(double gapX, double gapY, double gapZ) {
        double x = gapX * PULL_GAIN, y = gapY * PULL_GAIN, z = gapZ * PULL_GAIN;
        double len = Math.sqrt(x * x + y * y + z * z);
        if (len > MAX_PULL) {
            double k = MAX_PULL / len;
            x *= k;
            y *= k;
            z *= k;
        }
        return new double[] {x, y, z};
    }

    /** True on the ticks a marionette puppet is forced to strike. */
    public static boolean strikeDue(int age) {
        return age > 0 && age % STRIKE_INTERVAL_TICKS == 0;
    }

    /** True on the ticks the held body jerks. */
    public static boolean twitchDue(int age) {
        return age > 0 && age % TWITCH_PERIOD_TICKS == 0;
    }
}
