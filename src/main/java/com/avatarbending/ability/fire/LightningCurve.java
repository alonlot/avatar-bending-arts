package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;

/**
 * Every number of Lightning (Fire spec ability 13, Master tier) as pure maths - no Minecraft types.
 * Canon: "lightning generation / lightning redirection". The charge (hold) resolves into a
 * travelling bolt on release, exactly like every other charge-based ability here: a tap is a quick
 * narrow bolt, a full charge reaches further, hits wider, harder and burns longer. Every curve
 * clamps its charge to [0, 1], NaN counting as 0.
 *
 * <p>Costs: Lightning is the ultimate, so it is the most expensive ability in the roster
 * ({@link #CHI_COST}, billed up to twice that at full charge - {@code Ability.usesCharge()}) and has
 * the longest cooldown ({@link #COOLDOWN_TICKS}). The redirection stance is cheaper but its
 * cooldown outlasts its own duration by more than a factor of two, so it can never be held up
 * permanently ({@link #STANCE_TICKS} against {@link #REDIRECT_COOLDOWN_TICKS}).
 */
public final class LightningCurve {

    // ---- costs -------------------------------------------------------------------------------

    public static final float CHI_COST = 30f;
    public static final int COOLDOWN_TICKS = 200;
    public static final float REDIRECT_CHI_COST = 12f;
    public static final int REDIRECT_COOLDOWN_TICKS = 120;

    // ---- the bolt ----------------------------------------------------------------------------

    /** Flight speed in blocks per tick (4 = 80 blocks/s: it visibly travels, but it is lightning). */
    public static final double SPEED = 4.0;
    /** Reach, measured along the path from the muzzle: a tap and a full charge. */
    public static final double TAP_RANGE = 32.0;
    public static final double CHARGED_RANGE = 48.0;
    public static final float BASE_DAMAGE = 10.0f;
    public static final float CHARGED_DAMAGE = 22.0f;
    public static final float TAP_HIT_RADIUS = 0.4f;
    public static final float CHARGED_HIT_RADIUS = 0.8f;
    public static final int BASE_IGNITE_SECONDS = 3;
    /** Extra ignite seconds at full charge. */
    public static final int CHARGE_IGNITE_SECONDS = 3;
    /** Cap on blocks edited per impact (master spec 5.4): the 3x3x3 volume is at most 27, but it is
     *  support-filtered and this keeps one strike from setting a whole field alight. */
    public static final int BLOCK_BUDGET = 9;
    /** One spare tick of life beyond the flying steps (the tick the spent bolt fizzles). */
    public static final int LIFE_MARGIN_TICKS = 1;

    // ---- the redirection stance --------------------------------------------------------------

    /** How long the stance lasts, in ticks (2.5 s). */
    public static final int STANCE_TICKS = 50;
    /** How many distinct strikes one stance can turn away (a storm can strike twice). */
    public static final int STANCE_ABSORBS = 2;
    /** Base damage of a redirected bolt before {@code FireDamage.scale}: fixed, NOT the incoming
     *  bolt's damage, so redirecting can never amplify a stronger attack. */
    public static final float REDIRECT_DAMAGE = 12.0f;
    public static final double REDIRECT_RANGE = 40.0;
    public static final float REDIRECT_HIT_RADIUS = 0.6f;
    public static final int REDIRECT_IGNITE_SECONDS = 3;

    // ---- the body path (Iroh: in through one arm, through the stomach, out the other) ---------

    /** Ticks the redirect's arc crackles through the body after a strike is turned away. */
    public static final int ARC_TICKS = 10;

    /**
     * The path the redirected charge takes through the bender's body, in the bender's local frame
     * {@code {left, up, forward}} (blocks from the feet; forward is the look yaw): it enters at the
     * RIGHT hand's fingertips, runs back along the forearm and upper arm to the shoulder, down the
     * chest to the stomach (the lowest point, on the centre line), up the other side to the LEFT
     * shoulder, along that arm and out of the LEFT hand's fingertips. First point = where the
     * bolt comes in, last = where the new bolt leaves.
     */
    public static double[][] bodyPath() {
        return new double[][] {
                {-0.28, 1.50, 0.60},  // right fingertips (in)
                {-0.30, 1.25, 0.30},  // right elbow
                {-0.36, 1.38, 0.00},  // right shoulder
                {-0.12, 1.15, 0.12},  // chest, right of centre
                {0.00, 0.90, 0.14},   // stomach
                {0.12, 1.15, 0.12},   // chest, left of centre
                {0.36, 1.38, 0.00},   // left shoulder
                {0.30, 1.25, 0.30},   // left elbow
                {0.28, 1.50, 0.60}};  // left fingertips (out)
    }

    /**
     * The point a fraction {@code t} (0..1) of the way along the polyline {@code path} by arc length
     * (0 = first point, 1 = last): where the travelling arc's head is.
     */
    public static double[] pathPoint(double[][] path, double t) {
        double total = 0;
        for (int i = 0; i + 1 < path.length; i++) total += dist(path[i], path[i + 1]);
        double want = Math.max(0.0, Math.min(1.0, t)) * total;
        for (int i = 0; i + 1 < path.length; i++) {
            double seg = dist(path[i], path[i + 1]);
            if (want <= seg || i + 2 == path.length) {
                double f = seg < 1e-12 ? 0.0 : Math.min(1.0, want / seg);
                return new double[] {path[i][0] + (path[i + 1][0] - path[i][0]) * f,
                        path[i][1] + (path[i + 1][1] - path[i][1]) * f,
                        path[i][2] + (path[i + 1][2] - path[i][2]) * f};
            }
            want -= seg;
        }
        return path[path.length - 1].clone();
    }

    private static double dist(double[] a, double[] b) {
        return Math.sqrt((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1]) + (a[2] - b[2]) * (a[2] - b[2]));
    }

    /** A bodyPath point in world space for a bender standing at the feet position looking along
     *  {@code yawDegrees} (Minecraft yaw: 0 faces +Z, the bender's left is +X there). */
    public static double[] toWorld(double[] local, double feetX, double feetY, double feetZ, double yawDegrees) {
        double yaw = Math.toRadians(yawDegrees);
        double leftX = Math.cos(yaw), leftZ = Math.sin(yaw);
        double fwdX = -Math.sin(yaw), fwdZ = Math.cos(yaw);
        return new double[] {
                feetX + leftX * local[0] + fwdX * local[2],
                feetY + local[1],
                feetZ + leftZ * local[0] + fwdZ * local[2]};
    }

    private LightningCurve() {}

    public static double range(float charge) {
        return TAP_RANGE + (CHARGED_RANGE - TAP_RANGE) * clamp(charge);
    }

    public static float damage(float charge) {
        return BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * clamp(charge);
    }

    public static float hitRadius(float charge) {
        return TAP_HIT_RADIUS + (CHARGED_HIT_RADIUS - TAP_HIT_RADIUS) * clamp(charge);
    }

    public static int igniteSeconds(float charge) {
        return BASE_IGNITE_SECONDS + (int) (clamp(charge) * CHARGE_IGNITE_SECONDS);
    }

    /** 0 = ignite only the block in front of the hit face; 1 = the 3x3x3 volume (support-filtered).
     *  Widens only past half charge. */
    public static int blockIgniteRadius(float charge) {
        return clamp(charge) > 0.5f ? 1 : 0;
    }

    /** Ticks the bolt lives for a flight of {@code range} blocks (the last step is shortened). */
    public static int lifeTicksForRange(double range) {
        return ProjectileMath.lifeTicksFor(range, SPEED, LIFE_MARGIN_TICKS);
    }

    public static int lifeTicks(float charge) {
        return lifeTicksForRange(range(charge));
    }

    public static float clamp(float charge) {
        if (Float.isNaN(charge)) return 0f;
        return Math.max(0f, Math.min(1f, charge));
    }
}
