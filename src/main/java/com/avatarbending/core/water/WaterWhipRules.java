package com.avatarbending.core.water;

/**
 * #3 Water Whip, pure (spec section 2 row 3): how far and how hard the lash reaches, the curved
 * line it draws, the partial ice whip's haul and the water kick's run along the ground. No
 * Minecraft types.
 *
 * <p>The whip is not a beam: it trails the lead palm and bows out to the side the palm swept from,
 * lifting a little through the middle, and the end cracks on the line of the aim
 * ({@link #lateral}, {@link #lift}).
 */
public final class WaterWhipRules {
    /** L tap reach and full-hold reach (hold L: "longer, heavier whip"). */
    public static final double MIN_REACH = 6.0;
    public static final double MAX_REACH = 10.0;
    public static final float TAP_DAMAGE = 4f;
    public static final float HOLD_EXTRA_DAMAGE = 3f;
    /** What the body of the whip deals to anything else it sweeps through, as a share of the crack. */
    public static final float BODY_SHARE = 0.5f;
    /** How close the whip's body must pass to a creature's box to strike it (blocks). */
    public static final double BODY_RADIUS = 0.45;

    /** R: the partial ice whip reaches this far, and the frozen end is this share of its length. */
    public static final double ICE_REACH = 12.0;
    public static final float ICE_DAMAGE = 3f;
    public static final double FROZEN_SHARE = 0.35;
    /** Within this distance the haul stops (the target is already at the bender's feet). */
    public static final double HAUL_SLACK = 1.5;

    /** shift (D6): the low stream runs this far along the ground, sampled every {@link #KICK_STEP}. */
    public static final double KICK_RANGE = 8.0;
    public static final double KICK_STEP = 0.5;
    public static final float KICK_DAMAGE = 4f;
    /** Height of the arcing kick above the feet before the stream drops low. */
    public static final double KICK_ARC_HEIGHT = 1.7;

    /** Peak of sin(pi t)(1 - 0.35 t) on [0, 1] (at t = 0.4575), so the belly is exactly {@link #bow} wide. */
    private static final double BELLY_PEAK = 0.8325;

    /** The show's thick rope: width at the hand and at the tip (blocks), for a whip of unit heft. */
    public static final double ROOT_WIDTH = 0.4;
    public static final double TIP_WIDTH = 0.15;
    /** Charge (0..1) at which L is a held (full) whip: two ropes, one from each hand. */
    public static final float FULL_CHARGE = 0.6f;
    /** Ticks between the lead hand's rope and the off hand's rope of a full whip (0.3 s). */
    public static final int TWIN_DELAY_TICKS = 6;
    /** Overhead hump of the off hand's rope as a share of the lead rope's (one high, one low). */
    public static final double OFF_HAND_HUMP = 0.4;

    /** Points along a drawn whip (the VFX ribbon and the body sweep share them). */
    public static final int PATH_POINTS = 12;

    /**
     * Fight feel (spec 1.2): the lash is not hit-scan. Its tip leaves the palm on the strike beat and
     * travels the whip's line at this speed (blocks per tick; spec range 1.5-3), hitting each creature
     * when the tip reaches it. A tapped 6 block whip arrives in 4 ticks, a full 10 block whip in 7.
     */
    public static final double TIP_SPEED = 1.6;
    /**
     * The snap: a tap (and a full hold) strikes this many ticks after the release (0.3 s), inside the Light
     * class windup of 3-10 ticks (spec 1.1). {@code WaterAnimations} keys the clip's strike to it.
     */
    public static final int SNAP_WINDUP_TICKS = 6;
    public static final int MIN_LIGHT_WINDUP_TICKS = 3;
    public static final int MAX_LIGHT_WINDUP_TICKS = 10;

    // ---- the flip: both ropes of a full whip hook under a heavy target and toss it (show W19) ------------------------

    /** A target at least this wide (blocks, with 0.01 slack for float widths such as the golem's 1.4f) is heavy: iron golem, ravager. A boat or minecart is always heavy. */
    public static final double HEAVY_WIDTH = 1.4;
    /** How high the flip tosses its target (blocks). */
    public static final double FLIP_LIFT = 1.5;
    /** The toss turns the target half a roll (degrees) over this many ticks. */
    public static final double FLIP_ROLL_DEGREES = 180.0;
    public static final int FLIP_ROLL_TICKS = 10;
    /** The ropes stay hooked and follow the target up for this many ticks after the toss. */
    public static final int FLIP_FOLLOW_TICKS = 8;
    /** Gravity (blocks per tick squared) of a living body and of a boat or minecart in the air. */
    public static final double GRAVITY_LIVING = 0.08;
    public static final double GRAVITY_VEHICLE = 0.04;
    /** Share of the crack's damage a flipped creature takes (vehicles take none). */
    public static final float FLIP_DAMAGE_SHARE = 0.6f;

    /** Whether the full whip flips instead of lashing: a boat or minecart, or a body {@link #HEAVY_WIDTH} wide or more. */
    public static boolean isHeavy(double boundingBoxWidth, boolean vehicle) {
        return vehicle || (Double.isFinite(boundingBoxWidth) && boundingBoxWidth >= HEAVY_WIDTH - 0.01);
    }

    /** How far under the target's middle each rope's hook sits, across the whip's line (blocks): tucked under its edge. */
    public static double hookOffset(double boundingBoxWidth) {
        double w = Double.isFinite(boundingBoxWidth) ? boundingBoxWidth : 1.0;
        return Math.max(0.2, w * 0.5 - 0.2);
    }

    /** How high a body launched at upward speed {@code v0} (blocks per tick) rises with {@code gravity} and the usual 0.98 drag. */
    public static double riseOf(double v0, double gravity) {
        double v = v0, y = 0;
        for (int i = 0; i < 200 && v > 0; i++) {
            y += v;
            v = (v - gravity) * 0.98;
        }
        return y;
    }

    /** The upward launch speed that tosses a body {@code height} blocks under {@code gravity} (bisection on {@link #riseOf}). */
    public static double liftVelocity(double height, double gravity) {
        double lo = 0, hi = 4;
        for (int i = 0; i < 40; i++) {
            double mid = 0.5 * (lo + hi);
            if (riseOf(mid, gravity) < height) lo = mid; else hi = mid;
        }
        return 0.5 * (lo + hi);
    }

    private WaterWhipRules() {}

    /** Ticks the tip needs to run a whip of {@code length} blocks, from the strike tick: {@code ceil(length / speed)}, at least 1. */
    public static int travelTicks(double length) {
        if (!(length > 0) || !Double.isFinite(length)) return 1;
        return Math.max(1, (int) Math.ceil(length / TIP_SPEED - 1e-9));
    }

    /** How far along the whip (0 = palm, 1 = full length) the tip is {@code ticksAfterStrike} after the strike beat. */
    public static double tipFraction(double ticksAfterStrike, double length) {
        if (!(length > 0) || !Double.isFinite(length) || !(ticksAfterStrike > 0)) return 0.0;
        return Math.min(1.0, ticksAfterStrike * TIP_SPEED / length);
    }

    /** The tick after the strike beat on which the tip reaches something {@code distance} blocks along the whip. */
    public static int arrivalTick(double distance) { return travelTicks(distance); }

    /** Whether a charge makes the full (twin rope) whip. */
    public static boolean isFull(float charge) { return Float.isFinite(charge) && charge >= FULL_CHARGE; }

    /** Rope width at {@code f} (0 = hand, 1 = tip) for a whip of {@code heft}: {@link #ROOT_WIDTH} tapering to {@link #TIP_WIDTH}. */
    public static double ropeWidth(double f, double heft) {
        double scale = 0.85 + 0.15 * Math.max(0.5, Math.min(2.5, Double.isFinite(heft) ? heft : 1.0));
        return (ROOT_WIDTH + (TIP_WIDTH - ROOT_WIDTH) * clamp01(f)) * scale;
    }

    public static double reach(float charge) { return MIN_REACH + (MAX_REACH - MIN_REACH) * clamp01(charge); }

    public static float crackDamage(float charge) { return TAP_DAMAGE + HOLD_EXTRA_DAMAGE * clamp01(charge); }

    public static float bodyDamage(float charge) { return crackDamage(charge) * BODY_SHARE; }

    public static double knockback(float charge) { return 0.4 + 0.4 * clamp01(charge); }

    /** How far out the whip bows to the side, for a whip of {@code length} blocks (a sixth of it, at most 1.6). */
    public static double bow(double length) {
        return Math.max(0.0, Math.min(1.6, length / 6.0));
    }

    /**
     * Sideways offset at {@code f} (0 = the palm, 1 = the tip) of a whip of {@code length}: zero at
     * both ends, widest a little before the middle (the trailing belly of the sweep), never past
     * {@link #bow}.
     */
    public static double lateral(double f, double length) {
        double t = clamp01(f);
        return bow(length) * Math.sin(Math.PI * t) * (1.0 - 0.35 * t) / BELLY_PEAK;
    }

    /**
     * Upward offset at {@code f}: the whip lifts through the middle of its length and rolls in an
     * S toward the tip (the wave travelling down a cracking whip) - zero at both ends.
     */
    public static double lift(double f, double length) {
        return lift(f, length, false);
    }

    /** Peak height of the primary lash's overhead hump for a whip of {@code length}: 0.35 of it, at most 2.5 blocks. */
    public static double overheadPeak(double length) {
        return Math.max(0.0, Math.min(2.5, 0.35 * length));
    }

    /**
     * {@link #lift(double, double)}; with {@code overhead} (the primary lash) the rope also rises from the
     * hand up over the caster's head and drops onto the target: a hump of {@link #overheadPeak} that peaks
     * a little before the middle (f = 0.4) and is zero at both ends.
     */
    public static double lift(double f, double length, boolean overhead) {
        return lift(f, length, overhead ? 1.0 : 0.0);
    }

    /** {@link #lift(double, double, boolean)} with the overhead hump scaled by {@code humpScale} (1 = full, 0 = none). */
    public static double lift(double f, double length, double humpScale) {
        double t = clamp01(f);
        double hump = humpScale > 0 ? humpScale * overheadPeak(length) * Math.sin(Math.PI * Math.pow(t, 0.75)) : 0.0;
        return hump + bow(length) * (0.35 * Math.sin(Math.PI * t) + 0.3 * Math.sin(2 * Math.PI * t) * (1.0 - t));
    }

    /** Share of the whip, from the palm, that stays liquid on the partial ice whip. */
    public static boolean frozenAt(double f) { return clamp01(f) >= 1.0 - FROZEN_SHARE; }

    /**
     * The frozen end hauls the target in: the velocity (x, y, z) to give a target {@code dx, dy, dz}
     * from the bender (target minus bender). Horizontal speed grows with the distance so a far
     * target arrives about as fast as a near one, with a small lift so it clears the ground; zero
     * inside {@link #HAUL_SLACK}.
     */
    public static double[] haul(double dx, double dy, double dz) {
        double flat = Math.sqrt(dx * dx + dz * dz);
        if (!(flat > HAUL_SLACK) || !Double.isFinite(flat)) return new double[] {0, 0, 0};
        double speed = Math.max(0.45, Math.min(1.4, 0.25 + 0.11 * flat));
        double lift = Math.max(0.2, Math.min(0.45, 0.2 + 0.02 * flat - 0.05 * Math.max(0, dy)));
        return new double[] {-dx / flat * speed, lift, -dz / flat * speed};
    }

    /** Distances along the ground the water kick's stream checks, 1 block out to {@link #KICK_RANGE}. */
    public static int kickSamples() { return (int) Math.floor((KICK_RANGE - 1.0) / KICK_STEP) + 1; }

    public static double kickDistance(int sample) { return 1.0 + KICK_STEP * sample; }

    private static double clamp01(double v) { return Double.isFinite(v) ? Math.max(0, Math.min(1, v)) : 0; }

    private static float clamp01(float v) { return Float.isFinite(v) ? Math.max(0f, Math.min(1f, v)) : 0f; }

    /** The frozen end's cuff and thick rope grow in over this many ticks, with a frost flash at the start. */
    public static final int FREEZE_GROW_TICKS = 3;
    public static final int FROST_FLASH_TICKS = 5;
    /** Length of the thick frozen rope behind the cuff, in blocks. */
    public static final double FROZEN_ROPE_LENGTH = 1.5;

    /** 0..1 growth of the cuff {@code age} ticks after the freeze. */
    public static double freezeGrow(double age) {
        return clamp01(age / FREEZE_GROW_TICKS);
    }

    /** 0..1 brightness of the frost flash {@code age} ticks after the freeze: full at once, gone after the flash. */
    public static double frostFlash(double age) {
        return clamp01(1.0 - age / FROST_FLASH_TICKS);
    }
}
