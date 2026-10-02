package com.avatarbending.ability.fire;

/**
 * The numbers of Fire Breathing (Fire spec ability 11; canon "fire breathing / wall of fiery breath
 * / smokescreen"), as pure constants and arithmetic with no Minecraft types, so every curve is
 * JUnit-testable. Spec: "L hold: mouth cone - hold: wider - R: wall of breath - shift: obscuring
 * smoke"; Master tier.
 *
 * <ul>
 *   <li><b>L, the breath</b> ({@code FireBreathing}): a cone of fire from the mouth that follows the
 *       caster's head for {@link #CONE_LIFE_TICKS} ticks. Its far end is {@link #CONE_BASE_RADIUS}
 *       blocks wide at a tap and {@link #CONE_CHARGED_RADIUS} at full charge ({@link #coneRadius}:
 *       "hold: wider").</li>
 *   <li><b>R, the wall</b> ({@code FireBreathingWall}): wider and longer than the cone, held
 *       {@link #WALL_LIFE_TICKS} ticks, and fixed where it was breathed (a wall does not turn with
 *       the head). It also lights a line of fire along the ground.</li>
 *   <li><b>Shift, the smokescreen</b> ({@code FireBreathingSmoke}): no damage at all; a cloud
 *       {@link #SMOKE_RADIUS} blocks across, {@link #SMOKE_FORWARD} ahead of the caster, that blinds
 *       the hostile creatures standing in it for {@link #SMOKE_BLIND_TICKS} ticks, renewed every
 *       {@link #SMOKE_REFRESH_TICKS} ticks while they stay.</li>
 * </ul>
 * Every charge-taking method clamps to [0, 1], NaN counting as 0.
 */
public final class FireBreathCurve {

    // ---- shared ------------------------------------------------------------------------------

    /** Fire damage of one breath hit (the plan's number); a creature is hurt at most once per breath. */
    public static final float DAMAGE = 2.5f;
    /** Seconds a creature the breath actually hurt burns (a refused hit never ignites). */
    public static final int IGNITE_SECONDS = 4;
    /** Radius of the breath where it leaves the mouth. */
    public static final double MOUTH_RADIUS = 0.3;
    /** Ticks the flame front takes to reach full length: the breath is an exhale, not a laser. */
    public static final int FRONT_TICKS = 3;
    /** Where the mouth is relative to the eye: this far along the look and this far below. */
    public static final double MOUTH_AHEAD = 0.3;
    public static final double MOUTH_BELOW = 0.15;

    // ---- L: the cone ---------------------------------------------------------------------------

    public static final int CONE_LIFE_TICKS = 10;
    public static final double CONE_LENGTH = 5.0;
    public static final double CONE_BASE_RADIUS = 1.0;
    public static final double CONE_CHARGED_RADIUS = 2.5;
    /** Blocks the cone may light (the spot it ends on). */
    public static final int CONE_BLOCK_CAP = 2;

    // ---- R: the wall -----------------------------------------------------------------------------

    public static final int WALL_LIFE_TICKS = 20;
    public static final double WALL_LENGTH = 6.0;
    public static final double WALL_RADIUS = 2.5;
    /** Blocks the wall may light: where it ends plus a line of fire along the ground. */
    public static final int WALL_BLOCK_CAP = 6;
    /** Spacing of the ground fires along the wall. */
    public static final double WALL_FIRE_SPACING = 1.5;

    // ---- shift: the smokescreen ---------------------------------------------------------------------

    public static final int SMOKE_LIFE_TICKS = 30;
    public static final double SMOKE_RADIUS = 4.0;
    /** The cloud's centre is this far ahead of the caster's eye (less if a wall is nearer). */
    public static final double SMOKE_FORWARD = 2.0;
    /** The cloud never sits closer than this to a wall it is breathed against. */
    public static final double SMOKE_WALL_MARGIN = 0.3;
    /** Blindness duration given to a creature in the cloud, in ticks (2 seconds). */
    public static final int SMOKE_BLIND_TICKS = 40;
    /** The cloud re-applies the blindness this often while a creature stays in it. */
    public static final int SMOKE_REFRESH_TICKS = 10;

    private FireBreathCurve() {}

    /** Radius of the cone's far end for a charge: {@link #CONE_BASE_RADIUS} for a tap up to {@link #CONE_CHARGED_RADIUS}. */
    public static double coneRadius(float charge) {
        return CONE_BASE_RADIUS + (CONE_CHARGED_RADIUS - CONE_BASE_RADIUS) * clamp(charge);
    }

    /**
     * How much of its length the flame front has reached {@code age} ticks after the breath began:
     * 0 at age 0, {@code age / FRONT_TICKS} after, exactly 1 from {@link #FRONT_TICKS} on.
     */
    public static double frontFraction(int age) {
        if (age <= 0) return 0.0;
        if (age >= FRONT_TICKS) return 1.0;
        return age / (double) FRONT_TICKS;
    }

    /**
     * How far from the origin the breath currently reaches: the flame front's advance
     * ({@link #frontFraction}) along {@code length}, stopped by a wall {@code distanceToWall} blocks
     * away (negative or NaN = no wall known, so the front alone decides). Never negative, never past
     * {@code length}.
     */
    public static double reach(double length, int age, double distanceToWall) {
        double front = length * frontFraction(age);
        if (distanceToWall >= 0.0) front = Math.min(front, distanceToWall); // false for NaN
        return Math.max(0.0, Math.min(length, front));
    }

    /** Whether the cloud blinds on this tick of its life (age counted from 1): first tick, then every refresh. */
    public static boolean smokeRefreshes(int age) {
        return age >= 1 && (age - 1) % SMOKE_REFRESH_TICKS == 0;
    }

    /**
     * Whether the construct must re-send its anchored effect on this tick: a cone every tick (it
     * follows the head, and the spec's directions are not rotated with the entity), a fixed wall or
     * cloud only while its front is still advancing (after that the sustained effect just holds).
     */
    public static boolean redrawsOn(boolean followsHead, int age) {
        return followsHead || age <= FRONT_TICKS;
    }

    /**
     * Where the cloud's centre sits: {@link #SMOKE_FORWARD} blocks along the look, pulled back from a
     * wall {@code distanceToWall} blocks away by {@link #SMOKE_WALL_MARGIN} (never behind the eye;
     * negative or NaN distance = no wall).
     */
    public static double smokeOffset(double distanceToWall) {
        double d = SMOKE_FORWARD;
        if (distanceToWall >= 0.0) d = Math.min(d, distanceToWall - SMOKE_WALL_MARGIN);
        return Math.max(0.0, d);
    }

    static float clamp(float v) {
        if (Float.isNaN(v)) return 0f;
        return Math.max(0f, Math.min(1f, v));
    }
}
