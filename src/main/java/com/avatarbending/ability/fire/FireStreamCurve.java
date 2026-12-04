package com.avatarbending.ability.fire;

import java.util.Arrays;

/**
 * The numbers behind Fire Stream and its tracking variant, as pure maths (no Minecraft types), so
 * every curve is JUnit-testable. Canon: "fire streams / pressurized fire blast / fire missiles",
 * Iroh's steady open-palm pressure (Fire spec, ability 2).
 *
 * <p><b>The held-charge convention.</b> A cast is resolved once, at release, with an accumulated
 * {@code charge} in [0, 1] (the Plan 1A engine has no per-tick ability lifecycle). So the spec's
 * "L hold: continuous stream / charge: pressurized torrent" is ONE resolved jet whose reach,
 * width, damage and the number of targets it can punch through all rise with the charge: a tap is
 * a short thin lick of flame, a full charge a long wide torrent. Every method clamps its charge
 * to [0, 1], NaN counting as 0.
 *
 * <p>The tracking variant ("R: streams that track the target", "fire missiles") is a separate
 * set of constants below: a single homing {@code FireProjectileConstruct}, not a jet.
 */
public final class FireStreamCurve {

    // ---- the primary stream (all values: tap -> full charge) ----
    public static final double BASE_RANGE = 14.0;
    public static final double CHARGED_RANGE = 26.0;
    public static final float BASE_DAMAGE = 4.0f;
    public static final float CHARGED_DAMAGE = 10.0f;
    public static final int BASE_IGNITE_SECONDS = 4;
    /** Extra ignite seconds at full charge. */
    public static final int CHARGE_IGNITE_SECONDS = 4;
    /** Added to every side of a target's box when testing the jet (half its width). */
    public static final float BASE_RADIUS = 0.3f;
    public static final float CHARGED_RADIUS = 0.8f;
    /** A tap stops at the first creature; a full charge punches through up to this many. */
    public static final int BASE_MAX_TARGETS = 1;
    public static final int CHARGED_MAX_TARGETS = 3;
    /** Blocks the jet may light per cast (master spec 5.4 cap; the plan's "capped at 6"). */
    public static final int BASE_BLOCK_CAP = 3;
    public static final int CHARGED_BLOCK_CAP = 6;
    /** Distance between the points along the jet where it tries to light a block. */
    public static final double IGNITE_SPACING = 1.0;

    /** Extra ticks the jet keeps flowing after the strike at full charge (a tap has none): the flow is re-drawn for 2 s and the last pulse lives about 0.8 s, so the stream is on screen for about 2.8 s (the show holds 1.4 s or more). Visual only: damage is dealt once, on the strike. */
    public static final int FULL_FLOW_TICKS = 40;
    /** Gap between the flame pulses that keep the jet visible while it flows. */
    public static final int FLOW_PULSE_TICKS = 4;
    /**
     * How far ahead of the eye (along the look vector) the creature sweep starts: a creature at or
     * behind the caster is never struck. Without it a torrent's wide box (0.8 on every side) reached
     * back past the eye and struck a creature standing behind the caster at t = 0.
     */
    public static final double SWEEP_START = 0.3;

    // ---- the tracking variant ----
    /** How far off the look vector (a cone half-angle, degrees) a target may be and still be locked. */
    public static final double LOCK_HALF_ANGLE_DEGREES = 30.0;
    public static final double LOCK_RANGE = 20.0;
    public static final double TRACK_SPEED = FireTimings.TRACK_SPEED;
    public static final double TRACK_RANGE = 24.0;
    public static final double TRACK_TURN_DEGREES_PER_TICK = 15.0;
    public static final float TRACK_DAMAGE = 7.0f;
    public static final int TRACK_IGNITE_SECONDS = 6;
    public static final float TRACK_HIT_RADIUS = 0.5f;
    public static final int TRACK_BLOCK_BUDGET = 3;
    /** Visual strength (0-1) of the missile's flame, see {@code FireProjectileVfx}. */
    public static final float TRACK_POWER = 0.5f;

    private FireStreamCurve() {}

    public static double range(float charge) {
        return lerp(BASE_RANGE, CHARGED_RANGE, clamp(charge));
    }

    public static float damage(float charge) {
        return (float) lerp(BASE_DAMAGE, CHARGED_DAMAGE, clamp(charge));
    }

    public static int igniteSeconds(float charge) {
        return BASE_IGNITE_SECONDS + (int) (clamp(charge) * CHARGE_IGNITE_SECONDS);
    }

    /** Half the jet's width: added to every side of a target's box. */
    public static float radius(float charge) {
        return (float) lerp(BASE_RADIUS, CHARGED_RADIUS, clamp(charge));
    }

    /** How many creatures the jet can hurt: 1 for a tap, rising to {@link #CHARGED_MAX_TARGETS}. */
    public static int maxTargets(float charge) {
        float c = clamp(charge);
        return BASE_MAX_TARGETS + (int) (c * (CHARGED_MAX_TARGETS - BASE_MAX_TARGETS) + 1e-6f);
    }

    /** Blocks the jet may light, {@link #BASE_BLOCK_CAP} up to {@link #CHARGED_BLOCK_CAP}. */
    public static int blockCap(float charge) {
        return BASE_BLOCK_CAP + Math.round(clamp(charge) * (CHARGED_BLOCK_CAP - BASE_BLOCK_CAP));
    }

    /**
     * The indices of the (at most {@code max}) nearest hits, nearest first. {@code entries[i]} is
     * how far along the jet (a fraction, 0 = muzzle, 1 = its end) candidate {@code i} is struck, or
     * a negative number / NaN for "not struck", which is skipped. Ties keep the lower index.
     */
    public static int[] nearestHits(double[] entries, int max) {
        if (max <= 0) return new int[0];
        Integer[] order = new Integer[entries.length];
        int n = 0;
        for (int i = 0; i < entries.length; i++) {
            if (entries[i] >= 0.0) order[n++] = i; // false for NaN
        }
        Integer[] hit = Arrays.copyOf(order, n);
        Arrays.sort(hit, (a, b) -> {
            int c = Double.compare(entries[a], entries[b]);
            return c != 0 ? c : Integer.compare(a, b);
        });
        int[] out = new int[Math.min(n, max)];
        for (int i = 0; i < out.length; i++) out[i] = hit[i];
        return out;
    }

    /**
     * Distances from the muzzle (spacing, 2*spacing, ...) at which the jet of the given length
     * tries to light a block; every one is strictly inside the length. Empty for a length not
     * above one spacing or a non-positive/NaN spacing.
     */
    public static double[] igniteDistances(double length, double spacing) {
        if (!(spacing > 0.0) || !(length > spacing) || !Double.isFinite(length)) return new double[0];
        int n = (int) Math.ceil(length / spacing) - 1;
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = spacing * (i + 1);
        return out;
    }

    /**
     * Distance from the eye at which the creature sweep starts: {@link #SWEEP_START}, but never
     * beyond the jet's own end ({@code distanceToReach}, a wall right in front of the face); 0 for a
     * negative or NaN distance.
     */
    public static double sweepStart(double distanceToReach) {
        if (!(distanceToReach > 0.0)) return 0.0;
        return Math.min(SWEEP_START, distanceToReach);
    }

    /**
     * Whether a creature whose centre is {@code (dx, dy, dz)} from the eye is in front of the caster
     * (or exactly beside them): the dot product with the look vector {@code (lx, ly, lz)} is not
     * negative. A creature behind the caster is never struck; NaN is "not ahead".
     */
    public static boolean isAhead(double dx, double dy, double dz, double lx, double ly, double lz) {
        return dx * lx + dy * ly + dz * lz >= 0.0; // false for NaN
    }

    /** Ticks the missile may live: its flight time at {@link #TRACK_SPEED} plus a margin. */
    public static int trackLifeTicks() {
        return (int) Math.ceil(TRACK_RANGE / TRACK_SPEED) + 2;
    }

    /** Ticks after the strike the jet keeps flowing: 0 for a tap, {@link #FULL_FLOW_TICKS} at full charge. */
    public static int flowTicks(float charge) {
        return Math.round(FULL_FLOW_TICKS * clamp(charge));
    }

    /** Tick offsets after the strike at which the flowing jet is drawn again (empty for a tap). */
    public static int[] flowPulses(float charge) {
        int flow = flowTicks(charge);
        int n = 0;
        while ((n + 1) * FLOW_PULSE_TICKS < flow) n++;
        int[] out = new int[n];
        for (int i = 0; i < n; i++) out[i] = (i + 1) * FLOW_PULSE_TICKS;
        return out;
    }

    static float clamp(float charge) {
        if (Float.isNaN(charge)) return 0f;
        return Math.max(0f, Math.min(1f, charge));
    }

    private static double lerp(double a, double b, float t) {
        return a + (b - a) * t;
    }
}
