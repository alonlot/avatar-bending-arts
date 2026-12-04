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
    public static final int COOLDOWN_TICKS = FireTimings.cooldown("avatarbending:lightning");
    public static final float REDIRECT_CHI_COST = 12f;
    public static final int REDIRECT_COOLDOWN_TICKS = FireTimings.cooldown("avatarbending:lightning_redirect");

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

    /** Ticks the caught charge is held in the body before the new bolt leaves the out-hand (12-16 in the show's pacing). */
    public static final int REDIRECT_DELAY_TICKS = 14;
    /** Ticks the redirect's arc crackles through the body after a strike is turned away: the whole delay. */
    public static final int ARC_TICKS = REDIRECT_DELAY_TICKS;
    /** Ticks the arc's bright head takes to run from the in-hand's fingertips to the out-hand's. */
    public static final int ARC_TRAVEL_TICKS = 9;
    /** Length of a rigid arm plus the hand, in blocks (the shoulder is at {@code +-0.31, 1.38}). */
    public static final double ARM_REACH = 0.8;

    /** An arm's pose as the animation keys it: pitch (0 hanging, -90 forward) and roll (outward positive on the right arm). */
    public record ArmAngles(double pitch, double roll) {
        ArmAngles lerp(ArmAngles o, double t) {
            double f = Math.max(0.0, Math.min(1.0, t));
            return new ArmAngles(pitch + (o.pitch - pitch) * f, roll + (o.roll - roll) * f);
        }
    }

    /** The catch: the right arm straight out toward the hurler, the left arm back and low. */
    public static final ArmAngles CATCH_RIGHT = new ArmAngles(-10, 85), CATCH_LEFT = new ArmAngles(25, -10);
    /** The charge in the belly: the right arm folded to the stomach, the left arm drawn up. */
    public static final ArmAngles BELLY_RIGHT = new ArmAngles(-40, -35), BELLY_LEFT = new ArmAngles(-115, -12);
    /** The lunge: the left arm straight out along the look; the right swept back. */
    public static final ArmAngles LUNGE_LEFT = new ArmAngles(-92, -4);
    /** Ticks after the catch that the arms reach the belly pose. */
    public static final int FOLD_TICKS = 6;
    /** Ticks after the catch that the lunge pose is reached (the out-bolt leaves on it). */
    public static final int LUNGE_TICKS = REDIRECT_DELAY_TICKS;
    /** Ticks after the catch that the out-arm starts to swing from the belly pose to the lunge. */
    public static final int LUNGE_START_TICKS = REDIRECT_DELAY_TICKS - 3;

    /** The fingertip of an arm in the body frame {@code {left, up, forward}}: from the shoulder along the arm's direction. */
    public static double[] armTip(boolean right, ArmAngles a) {
        double p = Math.toRadians(a.pitch), r = Math.toRadians(a.roll);
        double down = Math.cos(p);
        double left = -down * Math.sin(r), up = -down * Math.cos(r), fwd = -Math.sin(p);
        double sx = right ? -0.31 : 0.31;
        return new double[] {sx + left * ARM_REACH, 1.38 + up * ARM_REACH, fwd * ARM_REACH};
    }

    /** The arms {@code tick} ticks after the catch: {right, left}. */
    public static ArmAngles[] armsAt(double tick) {
        ArmAngles right = CATCH_RIGHT.lerp(BELLY_RIGHT, tick / FOLD_TICKS);
        ArmAngles left = CATCH_LEFT.lerp(BELLY_LEFT, tick / FOLD_TICKS)
                .lerp(LUNGE_LEFT, (tick - LUNGE_START_TICKS) / (double) (LUNGE_TICKS - LUNGE_START_TICKS));
        return new ArmAngles[] {right, left};
    }

    /**
     * The path the caught charge takes {@code tick} ticks after the catch, body frame: the catching
     * hand's fingertips, along the arm to the shoulder, down the chest to the stomach, up to the other
     * shoulder, along that arm to the out-hand's fingertips. The arms move with the animation, so the
     * path does too. 9 points: first = where the bolt comes in, last = where the new bolt leaves.
     */
    public static double[][] redirectPath(double tick) {
        ArmAngles[] arms = armsAt(tick);
        double[] tipR = armTip(true, arms[0]), tipL = armTip(false, arms[1]);
        double[] shR = {-0.31, 1.38, 0.0}, shL = {0.31, 1.38, 0.0};
        double[] elbowR = {(tipR[0] + shR[0]) / 2, (tipR[1] + shR[1]) / 2, (tipR[2] + shR[2]) / 2};
        double[] elbowL = {(tipL[0] + shL[0]) / 2, (tipL[1] + shL[1]) / 2, (tipL[2] + shL[2]) / 2};
        return new double[][] {tipR, elbowR, shR, {-0.12, 1.15, 0.12}, {0.0, 0.9, 0.14},
                {0.12, 1.15, 0.12}, shL, elbowL, tipL};
    }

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
