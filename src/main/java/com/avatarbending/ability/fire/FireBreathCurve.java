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
 *       {@link #SMOKE_RADIUS} blocks across, {@link #SMOKE_FORWARD} ahead of the caster. Spec: "shift:
 *       obscuring smoke" - the cloud is the visual; the only mechanics added (labelled) are bounded and
 *       honest: every {@link #SMOKE_SCAN_TICKS} ticks, a mob in the cloud that is after the caster loses
 *       that target, and a player the caster may harm is blinded ONCE per cast for
 *       {@link #SMOKE_BLIND_TICKS} ticks. Mobs get no Blindness effect (vanilla mobs ignore it).</li>
 * </ul>
 * Every charge-taking method clamps to [0, 1], NaN counting as 0.
 */
public final class FireBreathCurve {

    // ---- shared ------------------------------------------------------------------------------

    /**
     * Base fire damage of the cone at a tap (before {@code FireDamage.scale}); a creature is hurt at
     * most once per breath. At full charge the cone does {@code 1 + 1} times this ({@link #coneDamage}),
     * so holding longer is wider AND stronger, like the chi bill it is charged ({@code usesCharge}).
     * The plan's 2.5 per creature was too little for a Master-tier ability that costs 12-24 chi.
     */
    public static final float CONE_DAMAGE = 4.0f;
    /** Base fire damage of the wall (before {@code FireDamage.scale}); it ignores charge. */
    public static final float WALL_DAMAGE = 4.0f;
    /**
     * A creature whose invulnerability counter is above this is in the first half of its damage
     * immunity frames: vanilla would swallow the breath's one hit (or let only the excess over the
     * last hit through), so the breath waits until the hit can land ({@link #canLandHit}).
     */
    public static final int HALF_IFRAMES = 10;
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
    /** Ticks a ground flame of the wall burns (construct-owned; no vanilla fire block, no vanilla smoke). */
    public static final int WALL_FLAME_LIFE_TICKS = 40;
    /** The drawn band of flame stands this far ahead of the mouth (blocks): between caster and a target about 7 away. */
    public static final double WALL_BAND_DISTANCE = 4.5;
    /** Height of the drawn band at full rise (blocks). */
    public static final float WALL_BAND_HEIGHT = 2.0f;
    /** The band is held at full height until this age of the wall, then sinks into the ground line by the end of its life. */
    public static final int WALL_BAND_HOLD_END_TICKS = 13;

    /** Share (0-1) of {@link #WALL_BAND_HEIGHT} the drawn band has at {@code age}: rises over the front ticks, holds, sinks. */
    public static float wallBandFraction(int age) {
        if (age <= 0) return 0f;
        if (age < FRONT_TICKS) return age / (float) FRONT_TICKS;
        if (age <= WALL_BAND_HOLD_END_TICKS) return 1f;
        if (age >= WALL_LIFE_TICKS) return 0f;
        return (WALL_LIFE_TICKS - age) / (float) (WALL_LIFE_TICKS - WALL_BAND_HOLD_END_TICKS);
    }

    /** A ground flame's pulse damage as a share of the wall's own hit (it pulses once a second). */
    public static final float WALL_FLAME_DAMAGE_FACTOR = 0.25f;

    // ---- shift: the smokescreen ---------------------------------------------------------------------

    public static final int SMOKE_LIFE_TICKS = 30;
    public static final double SMOKE_RADIUS = 4.0;
    /** The cloud's centre is this far ahead of the caster's eye (less if a wall is nearer). */
    public static final double SMOKE_FORWARD = 2.0;
    /** The DRAWN puff emits this many ticks (then its last puffs fade): about a second of smoke in all. */
    public static final int SMOKE_VISUAL_TICKS = 6;
    /** The drawn puff's radius, smaller than the gameplay cloud's so it never swallows the caster. */
    public static final double SMOKE_VISUAL_RADIUS = 2.0;
    /** The drawn puff sits this much further ahead than the gameplay centre. */
    public static final double SMOKE_VISUAL_AHEAD = 1.6;
    /** And this much lower (blocks), near the ground in front of the caster. */
    public static final double SMOKE_VISUAL_DROP = 1.0;
    /** The cloud never sits closer than this to a wall it is breathed against. */
    public static final double SMOKE_WALL_MARGIN = 0.3;
    /**
     * Blindness given to a player in the cloud, in ticks (1.5 seconds). Applied ONCE per player per cast
     * (never renewed), so the longest a single cast can blind someone is the cloud's life plus this
     * ({@value #SMOKE_LIFE_TICKS} + {@value #SMOKE_BLIND_TICKS} = 60 ticks) against the variant's 70 tick
     * cooldown: never a permanent lock.
     */
    public static final int SMOKE_BLIND_TICKS = 30;
    /** The cloud looks for mobs after the caster, and for players to blind, this often (ticks). */
    public static final int SMOKE_SCAN_TICKS = 2;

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

    /** Whether the cloud scans on this tick of its life (age counted from 1): first tick, then every {@link #SMOKE_SCAN_TICKS}. */
    public static boolean smokeScans(int age) {
        return age >= 1 && (age - 1) % SMOKE_SCAN_TICKS == 0;
    }

    /** Base damage of one hit of {@code mode} at {@code charge} (before {@code FireDamage.scale}): 0 for the smoke. */
    public static float damage(FireBreathMode mode, float charge) {
        return switch (mode) {
            case CONE -> coneDamage(charge);
            case WALL -> WALL_DAMAGE;
            case SMOKE -> 0f;
        };
    }

    /** Base cone damage for a charge: {@link #CONE_DAMAGE} at a tap, twice that at full charge (charge clamped, NaN = 0). */
    public static float coneDamage(float charge) {
        return CONE_DAMAGE * (1f + clamp(charge));
    }

    /**
     * Whether a creature with this {@code invulnerableTime} can take the breath's one hit: false while it
     * is above {@link #HALF_IFRAMES}. The breath leaves such a creature unmarked and tries again next
     * tick, so the hit is only spent when it can land. (A hit that is refused for any other reason, e.g.
     * PvP off, still consumes it.)
     */
    public static boolean canLandHit(int invulnerableTime) {
        return invulnerableTime <= HALF_IFRAMES;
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
