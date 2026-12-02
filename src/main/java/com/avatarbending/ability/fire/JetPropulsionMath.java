package com.avatarbending.ability.fire;

/**
 * The numbers and pure maths of Jet Propulsion (canon "jet propulsion / jet flight; jet-stepping;
 * wall run", Fire spec ability 12, MASTER tier): the primary flight, the Air Walk (jet-stepping)
 * variant and the Wall Run variant. No Minecraft types, so {@code JetPropulsionMathTest} can pin
 * every bound down.
 *
 * <h2>How the movement is driven</h2>
 * A jet that runs for several ticks is a small server-side timer entity
 * ({@code JetPropulsionConstruct}) that, each tick, writes the player's velocity from the functions
 * here and flags it for sync. The velocity it writes is the player's whole velocity for that tick
 * (it replaces the game's own gravity and drag for the duration), so the functions below are
 * self-contained: they are the displacement per tick, not an addition to the game's physics. Every
 * one is bounded (a horizontal cap, a vertical cap) whatever the aim, so no input can produce a
 * runaway.
 *
 * <h2>Bounded flight (no infinite flight)</h2>
 * <ul>
 *   <li>One cast flies at most {@link #FLIGHT_MAX_TICKS} ticks (2 s), the charge deciding how long
 *       ({@link #flightTicks});</li>
 *   <li>and all jets together may burn at most {@link #AIR_BUDGET_TICKS} ticks (3.5 s) of fuel
 *       between touches of the ground ({@link #grant}): the fuel used is remembered on the player
 *       and refilled by a cast made from solid ground ({@link #fuelUsedAtCast}). Chaining casts in
 *       mid-air therefore runs dry and the caster comes down.</li>
 *   <li>The slow-fall that cushions the landing is bounded too ({@link #slowFallTicks}): the
 *       thrust ticks actually bought plus a fixed tail, never open-ended.</li>
 * </ul>
 */
public final class JetPropulsionMath {
    private JetPropulsionMath() {}

    // ---- fuel ---------------------------------------------------------------------------------

    /** Thrust ticks a single flight may last: the shortest (a tap) and the longest (full charge). */
    public static final int FLIGHT_MIN_TICKS = 10;
    public static final int FLIGHT_MAX_TICKS = 40;
    /** A flight this long (a held charge, not a tap) also fires jets from the fists. */
    public static final int FLIGHT_FIST_JET_TICKS = 25;
    /** After the thrust ends the jets keep burning (fading) while the caster is still moving faster than this per tick. */
    public static final double COAST_MIN_SPEED = 0.35;
    /** The longest the coast may last, in ticks. */
    public static final int FLIGHT_COAST_TICKS = 40;
    /** The most fuel (ticks of any jet's thrust) that may be burned between touches of the ground. */
    public static final int AIR_BUDGET_TICKS = 70;
    /** Slow-fall ticks added after the thrust ends, so the caster floats down instead of dropping. */
    public static final int FLIGHT_SLOW_FALL_TAIL_TICKS = 60;
    public static final int AIR_WALK_SLOW_FALL_TAIL_TICKS = 40;
    public static final int WALL_RUN_SLOW_FALL_TAIL_TICKS = 0;
    /** Upper bound on any slow-fall effect these abilities apply. */
    public static final int MAX_SLOW_FALL_TICKS = 160;

    /** Thrust ticks for a charge in 0..1 (a non-finite charge counts as a tap). */
    public static int flightTicks(float charge) {
        double c = MovementRules.clamp(charge, 0.0, 1.0);
        return (int) Math.round(FLIGHT_MIN_TICKS + (FLIGHT_MAX_TICKS - FLIGHT_MIN_TICKS) * c);
    }

    /**
     * Thrust ticks actually granted: the {@code requested} ticks, cut to the fuel that is left
     * ({@link #AIR_BUDGET_TICKS} minus {@code fuelUsed}); 0 when the tank is empty.
     */
    public static int grant(int requested, int fuelUsed) {
        int left = Math.max(0, AIR_BUDGET_TICKS - Math.max(0, fuelUsed));
        return Math.max(0, Math.min(requested, left));
    }

    /**
     * Whether a cast counts as "from solid ground": the player's {@code onGround} flag is reported BY
     * THE CLIENT (a modified client can send it in mid-air for a free refill), so it only counts when
     * the SERVER also sees something solid right under the feet.
     */
    public static boolean standsOnSolidGround(boolean reportedOnGround, boolean serverSeesSupport) {
        return reportedOnGround && serverSeesSupport;
    }

    /** The fuel counted as used at the start of a cast: a cast from solid ground refills the tank. */
    public static int fuelUsedAtCast(boolean onGround, int storedFuelUsed) {
        return onGround ? 0 : Math.max(0, storedFuelUsed);
    }

    /** Slow-fall ticks for a jet that was granted {@code grantedTicks} of thrust, bounded. */
    public static int slowFallTicks(int grantedTicks, int tailTicks) {
        return Math.max(0, Math.min(MAX_SLOW_FALL_TICKS, Math.max(0, grantedTicks) + Math.max(0, tailTicks)));
    }

    // ---- primary: jet flight ------------------------------------------------------------------

    /** Cap on the launch velocity's length, whatever the charge. */
    public static final double MAX_BOOST_SPEED = 1.3;
    private static final double BOOST_H_BASE = 0.55, BOOST_H_CHARGE = 0.45;
    private static final double BOOST_Y_BASE = 0.55, BOOST_Y_CHARGE = 0.40;

    /** Per-tick velocity decay and thrust while flying, and the caps. */
    public static final double FLIGHT_DRAG = 0.92;
    public static final double FLIGHT_ACCEL = 0.16;
    public static final double MAX_FLIGHT_HORIZONTAL = 0.9;
    public static final double MAX_FLIGHT_UP = 0.6;
    public static final double MAX_FLIGHT_DOWN = 0.6;

    /**
     * The launch velocity {@code {x, y, z}}: a push along the look direction's horizontal part
     * ({@code 0.55..1.0} by charge) and a lift ({@code 0.55..0.95}), clamped to
     * {@link #MAX_BOOST_SPEED}. Looking straight up or down has no horizontal part.
     */
    public static double[] boostVelocity(double lookX, double lookY, double lookZ, float charge) {
        double c = MovementRules.clamp(charge, 0.0, 1.0);
        double[] dir = MovementRules.horizontalDir(lookX, lookZ);
        double h = BOOST_H_BASE + BOOST_H_CHARGE * c;
        double y = BOOST_Y_BASE + BOOST_Y_CHARGE * c;
        return MovementRules.clampMagnitude(dir[0] * h, y, dir[1] * h, MAX_BOOST_SPEED);
    }

    /**
     * One tick of steered flight: the velocity {@code (vx, vy, vz)} decays by {@link #FLIGHT_DRAG}
     * and is pushed {@link #FLIGHT_ACCEL} along the look vector (so the caster flies where they
     * look), then the horizontal speed is capped at {@link #MAX_FLIGHT_HORIZONTAL} and the vertical
     * speed to +/-{@link #MAX_FLIGHT_UP}/{@link #MAX_FLIGHT_DOWN}. Any non-finite input counts as 0.
     */
    public static double[] flightStep(double vx, double vy, double vz, double lookX, double lookY, double lookZ) {
        double len = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        double lx = 0, ly = 0, lz = 0;
        if (Double.isFinite(len) && len > 1e-6) {
            lx = lookX / len;
            ly = lookY / len;
            lz = lookZ / len;
        }
        double nx = MovementRules.clamp(vx, -10, 10) * FLIGHT_DRAG + lx * FLIGHT_ACCEL;
        double ny = MovementRules.clamp(vy, -10, 10) * FLIGHT_DRAG + ly * FLIGHT_ACCEL;
        double nz = MovementRules.clamp(vz, -10, 10) * FLIGHT_DRAG + lz * FLIGHT_ACCEL;
        double h = Math.sqrt(nx * nx + nz * nz);
        if (h > MAX_FLIGHT_HORIZONTAL) {
            nx *= MAX_FLIGHT_HORIZONTAL / h;
            nz *= MAX_FLIGHT_HORIZONTAL / h;
        }
        ny = MovementRules.clamp(ny, -MAX_FLIGHT_DOWN, MAX_FLIGHT_UP);
        return new double[] {nx, ny, nz};
    }

    // ---- Air Walk (jet-stepping) ----------------------------------------------------------------

    public static final int AIR_WALK_TICKS = 40;
    /** A jet step (a flame burst under the foot) every this many ticks. */
    public static final int STEP_PERIOD = 6;
    public static final double STEP_LIFT = 0.2;
    public static final double STEP_DECAY = 0.08;
    /** Extra lift per tick during the FIRST period only: the jets lift the walker onto their cushion of air. */
    public static final double START_LIFT = 0.12;
    /** Horizontal speed of the air walk: about a sprint (0.28 blocks/tick). */
    public static final double AIR_WALK_SPEED = 0.28;

    /**
     * The air walk's velocity {@code {x, y, z}} at {@code tick}: {@link #AIR_WALK_SPEED} along the
     * look's horizontal part, and a vertical bob that starts each step at {@link #STEP_LIFT} and
     * falls by {@link #STEP_DECAY} a tick. Over one {@link #STEP_PERIOD} the bob sums to ZERO, so
     * the walker holds their height (a level walk on air) instead of climbing: bounded by the
     * {@link #AIR_WALK_TICKS} cap and the fuel, not by a rule that could be gamed. The first
     * period adds {@link #START_LIFT} a tick (0.72 blocks in all) so a walk begun on the ground
     * leaves it.
     */
    public static double[] airWalkVelocity(int tick, double lookX, double lookZ) {
        double[] dir = MovementRules.horizontalDir(lookX, lookZ);
        int phase = Math.floorMod(tick, STEP_PERIOD);
        double y = STEP_LIFT - STEP_DECAY * phase + (tick >= 0 && tick < STEP_PERIOD ? START_LIFT : 0.0);
        return new double[] {dir[0] * AIR_WALK_SPEED, y, dir[1] * AIR_WALK_SPEED};
    }

    /** True on the tick a jet step bursts (the first of each period). */
    public static boolean isStepTick(int tick) {
        return Math.floorMod(tick, STEP_PERIOD) == 0;
    }

    // ---- Wall Run ----------------------------------------------------------------------------

    public static final int WALL_RUN_TICKS = 24;

    /**
     * After the climb (vault over the top, or the fuel running out) the runner comes down on foot-jet
     * braking pulses instead of a Slow Fall: at most this many ticks, ending at once on touchdown.
     */
    public static final int WALL_DESCENT_TICKS = 40;
    /** A braking pulse fires from the feet every this many ticks of the descent. */
    public static final int BRAKE_PERIOD = 3;
    /** The fall speed a braking pulse sets (blocks/tick, downward). */
    public static final double BRAKE_FALL_SPEED = 0.12;

    public static boolean isBrakeTick(int descentTick) { return descentTick > 0 && descentTick % BRAKE_PERIOD == 0; }

    /** A wall run fires its foot jets on every step of this many ticks (the cast itself fires the first). */
    public static final int WALL_BURST_PERIOD = 1;

    public static boolean isWallBurstTick(int tick) { return tick >= 0 && tick % WALL_BURST_PERIOD == 0; }
    /** How far from the body centre a wall must be to start the run (blocks). */
    public static final double WALL_START_REACH = 1.2;
    /** How far the per-tick probe looks while running. */
    public static final double WALL_KEEP_REACH = 0.9;
    public static final double CLIMB_SPEED = 0.2;
    /** Small push into the wall that keeps the runner on it. */
    public static final double WALL_PRESS = 0.05;
    public static final double VAULT_UP = 0.5;
    public static final double VAULT_FORWARD = 0.25;
    /** A run must have climbed this many ticks before it ends in a vault over the top. */
    public static final int MIN_TICKS_FOR_VAULT = 2;

    /** The climbing velocity for a wall whose inward direction is {@code (wallDx, wallDz)} (a unit vector). */
    public static double[] wallRunVelocity(double wallDx, double wallDz) {
        double[] d = MovementRules.horizontalDir(wallDx, wallDz);
        return new double[] {d[0] * WALL_PRESS, CLIMB_SPEED, d[1] * WALL_PRESS};
    }

    /** The hop over the top of the wall when the wall ends: up and onto the ledge. */
    public static double[] vaultVelocity(double wallDx, double wallDz) {
        double[] d = MovementRules.horizontalDir(wallDx, wallDz);
        return new double[] {d[0] * VAULT_FORWARD, VAULT_UP, d[1] * VAULT_FORWARD};
    }
}
