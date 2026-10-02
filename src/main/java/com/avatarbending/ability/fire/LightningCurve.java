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
