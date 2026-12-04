package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;

/**
 * The numbers and the aiming/timing maths of Fireball Barrage and its scattering variant, with no
 * Minecraft types (JUnit-testable). Canon: "fireball barrage / cloud of flame darts" (Fire spec,
 * ability 3): "L: volley of small blasts - R: scattering darts that start fires".
 *
 * <p>A volley is a number of <b>jabs</b>, one every {@link Shape#jabIntervalTicks()} ticks; each jab
 * throws {@link Shape#dartsPerJab()} darts. The primary throws one dart per jab (a rapid line of
 * single jabs, "alternating jabs while stepping forward"); the scatter throws a fan of three per
 * jab. Jab 0 leaves in the cast tick; the later jabs are driven by the volley construct, one per
 * interval, each aimed along the caster's look vector AT THAT TICK.
 */
public final class FireballBarrageCurve {

    /** One tick of life beyond the flying steps, for the tick on which a spent dart fizzles. */
    public static final int DART_LIFE_MARGIN_TICKS = 1;
    /** The volley construct outlives its last jab by this many ticks (it removes itself then). */
    public static final int VOLLEY_TAIL_TICKS = 2;
    /** Largest total dart count any shape may ask for (bounds the entities one cast can spawn). */
    public static final int MAX_DARTS = 16;

    /**
     * How one volley is thrown and what each dart does.
     *
     * @param jabs              jabs in the volley, 1 or more
     * @param dartsPerJab       darts thrown by each jab, 1 or more
     * @param jabIntervalTicks  ticks between one jab and the next
     * @param fanHalfDegrees    for {@code dartsPerJab > 1}: the darts of a jab are spread evenly across
     *                          +-this many degrees of yaw (camera frame); 0 for single darts
     * @param fanRollDegrees    tilt of the fan's axis from horizontal (0 = a flat sideways spray; +-58 = a
     *                          diagonal fan, so a camera beside the caster sees the darts part in height
     *                          as well as sideways); the tilt alternates sign from one jab to the next
     * @param fanPitchBiasDegrees added to every dart's pitch (negative = the fan sits lower, so it
     *                          spreads around the aim line instead of over it)
     * @param jitterDegrees     each dart is further off the nominal aim by up to this much, on both axes
     * @param speed             dart speed, blocks per tick
     * @param range             blocks a dart flies before it fizzles
     * @param damage            base fire damage of one dart (before {@code FireDamage.scale})
     * @param hitRadius         added to each side of a target's box when testing a hit
     * @param igniteSeconds     seconds a struck creature burns
     * @param blockIgniteRadius 0 = only the block in front of the hit face
     * @param blockBudget       blocks one DART may ignite on landing; 0 = it ignites nothing
     * @param power             0 to 1 visual strength (small: these are small blasts)
     */
    public record Shape(int jabs, int dartsPerJab, int jabIntervalTicks, double fanHalfDegrees,
                        double fanRollDegrees, double fanPitchBiasDegrees, double jitterDegrees, double speed, double range, float damage, float hitRadius,
                        int igniteSeconds, int blockIgniteRadius, int blockBudget, float power) {
        /** A flat fan (no roll): the shape of the primary and of older callers. */
        public Shape(int jabs, int dartsPerJab, int jabIntervalTicks, double fanHalfDegrees,
                     double jitterDegrees, double speed, double range, float damage, float hitRadius,
                     int igniteSeconds, int blockIgniteRadius, int blockBudget, float power) {
            this(jabs, dartsPerJab, jabIntervalTicks, fanHalfDegrees, 0.0, 0.0, jitterDegrees, speed, range, damage,
                    hitRadius, igniteSeconds, blockIgniteRadius, blockBudget, power);
        }

        public Shape {
            if (!(Math.abs(fanRollDegrees) <= 90.0)) throw new IllegalArgumentException("roll " + fanRollDegrees);
            if (jabs < 1 || dartsPerJab < 1 || jabs * dartsPerJab > MAX_DARTS) {
                throw new IllegalArgumentException("bad volley size " + jabs + " x " + dartsPerJab);
            }
            if (jabIntervalTicks < 1) throw new IllegalArgumentException("interval " + jabIntervalTicks);
            if (!(fanHalfDegrees >= 0.0 && fanHalfDegrees <= 60.0)) throw new IllegalArgumentException("fan " + fanHalfDegrees);
            if (!(jitterDegrees >= 0.0 && jitterDegrees <= 30.0)) throw new IllegalArgumentException("jitter " + jitterDegrees);
            if (!(speed > 0.0 && range > 0.0)) throw new IllegalArgumentException("speed/range");
            if (!(damage >= 0f) || !(hitRadius >= 0f)) throw new IllegalArgumentException("damage/hitRadius");
        }
    }

    /** L: five single darts, one every 3 ticks (0.15 s), a tight cone. No fire on landing. */
    public static final Shape PRIMARY = new Shape(5, 1, 3, 0.0, 3.0,
            1.6, 16.0, 2.5f, 0.3f, 0, 0, 0, 0.2f);

    /**
     * Damage of one scatter dart. The claw throws five rods per jab instead of three, so each is
     * 3/5 of the old 1.5: a jab still deals about 4.5 when every rod lands.
     */
    public static final float SCATTER_DART_DAMAGE = 0.9f;

    /** R: three jabs of a five-rod claw fan, every 4 ticks. Each dart burns a creature 2 s and starts a fire. */
    public static final Shape SCATTER = new Shape(3, 5, 4, 25.0, 45.0, -3.0, 2.0,
            1.5, 14.0, SCATTER_DART_DAMAGE, 0.3f, 2, 0, 1, 0.02f);

    /**
     * Ticks between the cast and the first jab of the SCATTER: the release clip opens with a 0.3 s
     * cock-back and the server throws on its strike beat (the Fire Whip pattern). The primary
     * throws at once.
     */
    public static final int SCATTER_STRIKE_TICKS = FireTimings.FIREBALL_SCATTER_STRIKE_TICKS;
    /** Lifetime of the ground flame a scatter dart leaves where it lands (ticks), then it goes out. */
    public static final int FLAME_LIFE_TICKS = 40;
    /** A ground flame hurts for this fraction of the dart's (scaled) damage per pulse. */
    public static final float FLAME_DAMAGE_FRACTION = 0.2f;
    /** A new flame is not placed within this many blocks of one the same caster's volley already left. */
    public static final double FLAME_MIN_SPACING = 0.8;

    /** The claw hand sits this far to the caster's right, below the eye and ahead of it (blocks). */
    public static final double HAND_SIDE = 0.3, HAND_DROP = -0.45, HAND_FORWARD = 0.5;

    private FireballBarrageCurve() {}

    /**
     * Where the claw hand is: from {@code eye}, {@link #HAND_FORWARD} along the horizontal part of
     * {@code look}, {@link #HAND_SIDE} to the caster's right and {@link #HAND_DROP} down. A vertical
     * or zero look has no horizontal part; the hand then sits straight below the eye.
     */
    public static double[] handOrigin(double[] eye, double[] look) {
        double hl = Math.sqrt(look[0] * look[0] + look[2] * look[2]);
        double fx = 0, fz = 0, rx = 0, rz = 0;
        if (hl > 1e-6 && Double.isFinite(hl)) {
            fx = look[0] / hl; fz = look[2] / hl;
            rx = -fz; rz = fx; // right = look x up
        }
        return new double[] {eye[0] + fx * HAND_FORWARD + rx * HAND_SIDE, eye[1] + HAND_DROP,
                eye[2] + fz * HAND_FORWARD + rz * HAND_SIDE};
    }

    /** The cast-to-first-jab delay of a shape: {@link #SCATTER_STRIKE_TICKS} for a fan, else 0. */
    public static int strikeTicks(Shape shape) {
        return shape.dartsPerJab() > 1 ? SCATTER_STRIKE_TICKS : 0;
    }

    /** The fan axis tilt of jab {@code jab}: the shape's roll, sign alternating (jab 0 = +). */
    public static double rollDegrees(Shape shape, int jab) {
        return (jab & 1) == 0 ? shape.fanRollDegrees() : -shape.fanRollDegrees();
    }

    public static int totalDarts(Shape shape) {
        return shape.jabs() * shape.dartsPerJab();
    }

    /** Ticks after the cast on which jab {@code jab} is thrown (jab 0 = the cast tick itself). */
    public static int jabTick(Shape shape, int jab) {
        if (jab < 0) throw new IllegalArgumentException("jab " + jab);
        return jab * shape.jabIntervalTicks();
    }

    public static int lastJabTick(Shape shape) {
        return jabTick(shape, shape.jabs() - 1);
    }

    /** Ticks the volley construct lives: until its last jab plus a short tail. */
    public static int volleyLifeTicks(Shape shape) {
        return lastJabTick(shape) + VOLLEY_TAIL_TICKS;
    }

    /** Ticks one dart may live: its flying steps plus a margin. */
    public static int dartLifeTicks(Shape shape) {
        return ProjectileMath.lifeTicksFor(shape.range(), shape.speed(), DART_LIFE_MARGIN_TICKS);
    }

    /**
     * How many jabs, starting at {@code nextJab}, are due by tick {@code elapsed} after the cast.
     * More than one only if the volley missed ticks (it catches up rather than dropping jabs).
     */
    public static int dueJabs(Shape shape, int nextJab, long elapsed) {
        int n = 0;
        for (int j = Math.max(0, nextJab); j < shape.jabs() && jabTick(shape, j) <= elapsed; j++) n++;
        return n;
    }

    /** Yaw (degrees, camera frame, + = the caster's right) of dart {@code k} of a jab's fan. */
    public static double fanYawDegrees(Shape shape, int k) {
        int n = shape.dartsPerJab();
        if (n <= 1) return 0.0;
        int idx = Math.max(0, Math.min(n - 1, k));
        return -shape.fanHalfDegrees() + 2.0 * shape.fanHalfDegrees() * idx / (n - 1);
    }

    /**
     * The unit direction of one dart: the caster's {@code look} turned by {@code yawDegrees}
     * (+ = to the caster's right) and {@code pitchDegrees} (+ = up) in the camera frame. Both
     * offsets are clamped to +-60 degrees; a zero or non-finite look falls back to +Z.
     */
    public static double[] aim(double[] look, double yawDegrees, double pitchDegrees) {
        double[] f = unit(look);
        // right = look x up: facing +Z (south) the right hand is -X.
        double rx = -f[2], ry = 0.0, rz = f[0];
        double rl = Math.sqrt(rx * rx + rz * rz);
        if (rl < 1e-6) { // looking straight up or down: any horizontal axis will do
            rx = 1; rz = 0;
        } else {
            rx /= rl; rz /= rl;
        }
        // up' = right x look
        double ux = ry * f[2] - rz * f[1], uy = rz * f[0] - rx * f[2], uz = rx * f[1] - ry * f[0];
        double ty = Math.tan(Math.toRadians(clamp60(yawDegrees)));
        double tp = Math.tan(Math.toRadians(clamp60(pitchDegrees)));
        return unit(new double[] {
                f[0] + rx * ty + ux * tp,
                f[1] + ry * ty + uy * tp,
                f[2] + rz * ty + uz * tp});
    }

    /**
     * The direction of dart {@code k} of a jab: its fan slot plus a random jitter. {@code r1} and
     * {@code r2} are uniform samples in [-1, 1] (yaw and pitch); out-of-range or NaN samples are
     * clamped / counted as 0, so a bad random source cannot throw a dart sideways.
     */
    public static double[] dartDirection(Shape shape, double[] look, int k, double r1, double r2) {
        return dartDirection(shape, look, 0, k, r1, r2);
    }

    /** As above for jab {@code jab}: the fan slot is split into yaw and pitch by the jab's roll. */
    public static double[] dartDirection(Shape shape, double[] look, int jab, int k, double r1, double r2) {
        double slot = fanYawDegrees(shape, k);
        double roll = Math.toRadians(rollDegrees(shape, jab));
        double yaw = slot * Math.cos(roll) + sample(r1) * shape.jitterDegrees();
        double pitch = slot * Math.sin(roll) + shape.fanPitchBiasDegrees() + sample(r2) * shape.jitterDegrees();
        return aim(look, yaw, pitch);
    }

    private static double sample(double r) {
        if (Double.isNaN(r)) return 0.0;
        return Math.max(-1.0, Math.min(1.0, r));
    }

    private static double clamp60(double deg) {
        if (Double.isNaN(deg)) return 0.0;
        return Math.max(-60.0, Math.min(60.0, deg));
    }

    private static double[] unit(double[] v) {
        double len = Math.sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2]);
        if (!(len > 1e-9) || !Double.isFinite(len)) return new double[] {0, 0, 1};
        return new double[] {v[0] / len, v[1] / len, v[2] / len};
    }
}
