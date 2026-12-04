package com.avatarbending.ability.fire;

/**
 * The numbers and geometry of Leg Forms (Fire spec ability 9; canon "somersault kick / fire
 * dropkick / spiral flare kick / fire bomb") as pure constants and arithmetic (no Minecraft types,
 * so JUnit tests it). Every movement the family gives the CASTER is computed here and bounded, so
 * the abilities cannot be turned into flight (no variant ever adds upward velocity beyond one
 * somersault hop).
 *
 * <ul>
 *   <li><b>L, grounded - somersault kick</b> ({@code LegForms}): a backflip with a rising arc; the
 *       first creature in reach is hurt and, if the hit landed, launched skyward
 *       ({@link #launchY}). The caster hops up and back ({@link #somersaultHop}).</li>
 *   <li><b>L, airborne ("jump+L") - spiral flare kick</b> ({@code LegForms}): a jumping tornado
 *       kick, a damaging sweep all round the body ({@link #SPIRAL_RADIUS}).</li>
 *   <li><b>R, MODIFIER - fire dropkick</b> ({@code LegFormsDropkick}): an airborne downward
 *       double-leg: the caster is thrown along the look heading and always DOWNWARD
 *       ({@link #lungeVelocity}), and what is in front of them is hurt and pushed along it.</li>
 *   <li><b>shift, SHIFT - fire bomb</b> ({@code LegFormsFireBomb}): a downward explosive thrust: a
 *       blast around the landing spot and a ring of fire on the ground at its edge.</li>
 * </ul>
 */
public final class LegFormsMath {

    // ---- L: somersault kick (grounded) -------------------------------------------------------

    /** Arm's (and leg's) reach of the rising kick, blocks, along the look ray. */
    public static final double SOMERSAULT_REACH = 3.5;
    public static final float SOMERSAULT_DAMAGE = 6.0f;
    /** Upward speed (blocks per tick) a kicked creature is launched at, before knockback resistance:
     *  about four blocks of height ("launches enemy skyward"). */
    public static final double SOMERSAULT_LAUNCH = 0.9;
    public static final int SOMERSAULT_IGNITE_SECONDS = 2;
    /** The caster's own backflip hop: up (about 1.2 blocks, a normal jump) and backward. */
    public static final double HOP_UP = 0.42;
    public static final double HOP_BACK = 0.25;

    /**
     * The grounded kick's forward step, blocks per tick of initial speed: on the ground it carries the
     * caster about 0.7 blocks ({@code v / (1 - 0.546)}, ground drag 0.6 x 0.91), the fight-feel kick chain's
     * "step forward 0.5-1 block per kick".
     */
    public static final double KICK_STEP_SPEED = FireTimings.LEG_KICK_STEP_SPEED;

    /** The kick's step for a caster facing {@code yawDegrees}: {@link #KICK_STEP_SPEED} straight ahead, never up. */
    public static double[] kickStep(double yawDegrees) {
        if (!Double.isFinite(yawDegrees)) return new double[] {0.0, 0.0, 0.0};
        double yaw = Math.toRadians(yawDegrees);
        return new double[] {-Math.sin(yaw) * KICK_STEP_SPEED, 0.0, Math.cos(yaw) * KICK_STEP_SPEED};
    }

    // ---- L: spiral flare kick (airborne) -----------------------------------------------------

    /** Reach of the tornado kick from the middle of the body, blocks. */
    public static final double SPIRAL_RADIUS = 2.5;
    /** 0.8 x the somersault's damage (the plan's ratio): it hits everything around, not one target. */
    public static final float SPIRAL_DAMAGE = SOMERSAULT_DAMAGE * 0.8f;
    public static final double SPIRAL_KNOCKBACK = 0.35;
    public static final double SPIRAL_LIFT = 0.2;
    public static final int SPIRAL_IGNITE_SECONDS = 2;

    // ---- R: fire dropkick --------------------------------------------------------------------

    public static final double DROPKICK_REACH = 3.5;
    /** Half angle of the cone in front of the caster that the dropkick strikes, degrees. */
    public static final double DROPKICK_HALF_ANGLE = 30.0;
    public static final float DROPKICK_DAMAGE = 7.0f;
    /** Total speed of the lunge, blocks per tick. */
    public static final double LUNGE_SPEED = 1.0;
    /** Hard ceiling on any lunge speed that reaches {@link #lungeVelocity}. */
    public static final double MAX_LUNGE_SPEED = 1.2;
    /** The lunge always dives at least this far below the horizontal (a "downward" kick), degrees. */
    public static final double MIN_DIVE_DEGREES = 25.0;
    /** ...and never steeper than this, so a look straight down still carries a forward heading. */
    public static final double MAX_DIVE_DEGREES = 75.0;
    public static final double DROPKICK_PUSH = 0.5;
    public static final double DROPKICK_LIFT = 0.1;
    public static final int DROPKICK_IGNITE_SECONDS = 2;

    // ---- shift: fire bomb --------------------------------------------------------------------

    public static final float BOMB_DAMAGE = 8.0f;
    public static final double BOMB_RADIUS = 3.0;
    public static final double BOMB_KNOCKBACK = 0.5;
    public static final double BOMB_LIFT = 0.3;
    public static final int BOMB_IGNITE_SECONDS = 3;
    /** Points of the blast's edge ring ({@link #ringPoints}). */
    public static final int BOMB_RING_POINTS = 8;
    /** How far below an airborne caster's feet the thrust looks for the ground to blow up. */
    public static final double BOMB_DROP_REACH = 5.0;
    /** Downward speed an airborne caster is thrown at while the bomb goes off below them. */
    public static final double BOMB_SLAM_SPEED = 1.0;
    /** Upward speed of the grounded cast's leap (about 1.9 blocks of rise, apex near tick 6). */
    public static final double BOMB_HOP_SPEED = 0.52;
    /** Ticks after the cast at which the leaping caster is thrown down (just before the apex). */
    public static final int BOMB_DIVE_TICKS = 6;

    private LegFormsMath() {}

    // ---- movement given to the caster ---------------------------------------------------------

    /**
     * The somersault's hop for a caster facing {@code yawDegrees} (Minecraft yaw: 0 = +Z, 90 = -X):
     * {@link #HOP_BACK} blocks per tick directly BEHIND them and {@link #HOP_UP} up. Non-finite yaw
     * hops straight up (never NaN velocity).
     *
     * @return {x, y, z}
     */
    public static double[] somersaultHop(double yawDegrees) {
        if (!Double.isFinite(yawDegrees)) return new double[] {0.0, HOP_UP, 0.0};
        double yaw = Math.toRadians(yawDegrees);
        // Facing is (-sin yaw, cos yaw); behind is the opposite.
        return new double[] {Math.sin(yaw) * HOP_BACK, HOP_UP, -Math.cos(yaw) * HOP_BACK};
    }

    /**
     * The unit direction of a dropkick lunge for a caster looking along {@code yawDegrees} /
     * {@code pitchDegrees} (Minecraft convention: pitch positive = looking DOWN). The heading is the
     * caster's yaw; the pitch is clamped to {@link #MIN_DIVE_DEGREES}..{@link #MAX_DIVE_DEGREES}
     * below the horizontal, so the lunge ALWAYS goes downward ("an airborne downward double-leg")
     * and can never be steered up to fly. Non-finite input falls back to yaw 0 / the minimum dive.
     *
     * @return {x, y, z}, length 1
     */
    public static double[] lungeDirection(double yawDegrees, double pitchDegrees) {
        double yaw = Double.isFinite(yawDegrees) ? Math.toRadians(yawDegrees) : 0.0;
        double pitchDown = Double.isFinite(pitchDegrees) ? pitchDegrees : MIN_DIVE_DEGREES;
        pitchDown = Math.max(MIN_DIVE_DEGREES, Math.min(MAX_DIVE_DEGREES, pitchDown));
        double p = Math.toRadians(pitchDown);
        return new double[] {-Math.sin(yaw) * Math.cos(p), -Math.sin(p), Math.cos(yaw) * Math.cos(p)};
    }

    /**
     * The velocity a dropkick sets on the caster: {@link #lungeDirection} times {@code speed},
     * which is clamped to 0..{@link #MAX_LUNGE_SPEED} (non-finite speed is 0), so nothing a caller
     * passes can launch the caster.
     *
     * @return {x, y, z}; y is always <= 0
     */
    public static double[] lungeVelocity(double yawDegrees, double pitchDegrees, double speed) {
        double s = Double.isFinite(speed) ? Math.max(0.0, Math.min(MAX_LUNGE_SPEED, speed)) : 0.0;
        double[] d = lungeDirection(yawDegrees, pitchDegrees);
        return new double[] {d[0] * s, d[1] * s, d[2] * s};
    }

    /**
     * The vertical velocity a fire bomb leaves an airborne caster with: at least a
     * {@link #BOMB_SLAM_SPEED} dive, but a caster already falling faster keeps their speed (the
     * thrust never slows a fall and never adds upward speed).
     */
    public static double slamVelocityY(double currentVy) {
        double vy = Double.isFinite(currentVy) ? currentVy : 0.0;
        return Math.min(vy, -BOMB_SLAM_SPEED);
    }

    // ---- movement given to a struck creature --------------------------------------------------

    /**
     * The vertical speed a kicked creature ends up with: {@code launch} scaled by
     * {@code 1 - resistance} (knockback resistance, clamped to 0..1), but never LESS than it
     * already had (the kick's own vanilla knockback must not be undone) and never stacked on top
     * of it (a repeated kick cannot accumulate into an unbounded launch).
     */
    public static double launchY(double currentVy, double launch, double resistance) {
        double keep = 1.0 - clamp01(resistance);
        double vy = Double.isFinite(currentVy) ? currentVy : 0.0;
        return Math.max(vy, launch * keep);
    }

    /**
     * The velocity to ADD to a struck creature: {@code horizontal} blocks per tick directly along
     * (dx, dz) (the direction from the blast centre to the target, or a lunge heading) plus
     * {@code lift} upward, both scaled by {@code 1 - resistance}. A zero direction (a target
     * exactly at the centre; the plan's {@code normalize()} produced NaN here) is simply lifted.
     * Always finite.
     *
     * @return {x, y, z}
     */
    public static double[] outwardPush(double dx, double dz, double horizontal, double lift, double resistance) {
        double keep = 1.0 - clamp01(resistance);
        double len = Math.sqrt(dx * dx + dz * dz);
        if (!(len > 1e-6) || !Double.isFinite(len)) return new double[] {0.0, lift * keep, 0.0};
        return new double[] {dx / len * horizontal * keep, lift * keep, dz / len * horizontal * keep};
    }

    // ---- placement ----------------------------------------------------------------------------

    /**
     * {@code count} points evenly spaced on the horizontal circle of {@code radius} around
     * (cx, cz), starting due +X and going round.
     *
     * @return one {x, z} pair per point
     */
    public static double[][] ringPoints(double cx, double cz, double radius, int count) {
        int n = Math.max(0, count);
        double[][] out = new double[n][2];
        for (int i = 0; i < n; i++) {
            double angle = (Math.PI * 2.0 * i) / n;
            out[i][0] = cx + Math.cos(angle) * radius;
            out[i][1] = cz + Math.sin(angle) * radius;
        }
        return out;
    }

    private static double clamp01(double v) {
        return Double.isNaN(v) ? 0.0 : Math.max(0.0, Math.min(1.0, v));
    }
}
