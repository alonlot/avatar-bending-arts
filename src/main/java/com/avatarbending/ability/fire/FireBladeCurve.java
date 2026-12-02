package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;

/**
 * The numbers of Fire Blade (Fire spec ability 7; canon "fire blade / fire pinwheel"), as pure
 * constants and arithmetic (no Minecraft types).
 *
 * <ul>
 *   <li><b>L, the arc</b>: a "condensed arc that slices without destroying" - an instant melee
 *       crescent in front of the caster, {@link #ARC_RANGE} blocks long, {@link
 *       #ARC_YAW_HALF_DEGREES} either side of the look (a wide sideways sweep) and {@link
 *       #ARC_PITCH_HALF_DEGREES} up and down. It damages and never ignites anything and edits no
 *       blocks. Plan 1D's draft used a plain 40 degree cone; the sweep here is deliberately wider
 *       and flatter (labelled deviation), because the crescent of the animation travels across the
 *       body rather than straight ahead.</li>
 *   <li><b>R, the disc</b>: a "whirling long-range disc" - a real travelling projectile
 *       ({@code FireBladeDiscConstruct}, a {@code FireProjectileConstruct}) that flies
 *       {@link #DISC_RANGE} blocks and cuts through every creature in its path, hitting each once.</li>
 * </ul>
 */
public final class FireBladeCurve {

    // ---- L: the arc --------------------------------------------------------------------------

    /** Reach of the slash, measured from the eye to the nearest point of the target's box. */
    public static final double ARC_RANGE = 4.0;
    /** Half the horizontal sweep, degrees (a 120 degree crescent). */
    public static final double ARC_YAW_HALF_DEGREES = 60.0;
    /** Half the vertical spread, degrees. */
    public static final double ARC_PITCH_HALF_DEGREES = 35.0;
    public static final float ARC_DAMAGE = 6.0f;

    // ---- R: the disc -------------------------------------------------------------------------

    /** How far the disc flies, blocks (the plan's long-range number). */
    public static final double DISC_RANGE = 24.0;
    /** Blocks per tick (1.0 = 20 blocks/s: a travelling disc whose spin stays readable for the whole
     *  flight, crosses the range in 1.2 s). */
    public static final double DISC_SPEED = 1.0;
    /** Added to every side of a target's box when testing a hit (the plan's 0.9 sweep, slimmed). */
    public static final float DISC_HIT_RADIUS = 0.8f;
    public static final float DISC_DAMAGE = 8.0f;
    /** One spare tick beyond the flying steps, so the disc fizzles at exactly its range. */
    public static final int DISC_LIFE_MARGIN_TICKS = 1;

    private FireBladeCurve() {}

    /** Ticks the disc lives: {@code ceil(range / speed)} steps plus the fizzle margin. */
    public static int discLifeTicks() {
        return ProjectileMath.lifeTicksFor(DISC_RANGE, DISC_SPEED, DISC_LIFE_MARGIN_TICKS);
    }
}
