package com.avatarbending.ability.fire;

import com.avatarbending.primitive.ProjectileMath;

/**
 * The charge curve of Fire Fists' travelling fireball, as pure maths (no Minecraft types).
 * Canon: fire fists / fire jabs make "miniature fireballs and missiles of flame", and can be
 * "charged up to create larger, slower bursts" (Fire spec, ability 1).
 *
 * <p>A tap is small and fast; a full charge is larger, slower (60% of the tap speed), and burns
 * and hurts more. Damage and ignite seconds are the curves Fire Fists had before it became a
 * projectile (3 to 9, 3 to 7 seconds), and the block-ignite volume still widens to the full
 * 3x3x3 only past half charge. Every method clamps its charge to [0, 1], NaN counting as 0.
 */
public final class FireFistsCurve {

    /**
     * How far a fireball flies, in blocks, measured along its path from where it spawns (the
     * muzzle, {@code FireProjectileConstruct.MUZZLE_OFFSET} ahead of the eye) to where it fizzles:
     * the same for a tap and a full charge, because the construct shortens its last step to land
     * exactly on it. (The old raycast reached 18 blocks from the eye.)
     */
    public static final double RANGE = 18.0;

    /** Tap speed in blocks per tick (1.5 = 30 blocks/s: 12 blocks in 8 ticks, the fight-feel range of 1.5-3 blocks/tick). */
    public static final double TAP_SPEED = FireTimings.FIRE_FISTS_TAP_SPEED;
    /** A full charge flies at this fraction of the tap speed. */
    public static final double CHARGED_SPEED_FACTOR = FireTimings.FIRE_FISTS_CHARGED_SPEED_FACTOR;

    public static final float BASE_DAMAGE = 3.0f;
    public static final float CHARGED_DAMAGE = 9.0f;
    public static final int BASE_IGNITE_SECONDS = 3;
    /** Extra ignite seconds at full charge. */
    public static final int CHARGE_IGNITE_SECONDS = 4;

    /** Hit radius (half the box inflation around a target) for a tap and for a full charge. */
    public static final float TAP_HIT_RADIUS = 0.3f;
    public static final float CHARGED_HIT_RADIUS = 0.5f;

    /** One spare tick of life beyond the flying steps: the tick on which the spent fireball
     *  fizzles at exactly {@link #RANGE}. Also covers rounding. */
    public static final int LIFE_MARGIN_TICKS = 1;

    /** The charge (0..1) from which a release is the fully charged double-palm blast (27 of 30 ticks held). */
    public static final float FULL_CHARGE = 0.9f;

    private FireFistsCurve() {}

    /** True when {@code charge} is a full hold: the release gets the charged-blast sound, not the jab's. */
    public static boolean isFullyCharged(float charge) {
        return clamp(charge) >= FULL_CHARGE;
    }

    /** Flight speed in blocks per tick: falls linearly from {@link #TAP_SPEED} to 80% of it. */
    public static double speed(float charge) {
        return TAP_SPEED * (1.0 - (1.0 - CHARGED_SPEED_FACTOR) * clamp(charge));
    }

    public static float hitRadius(float charge) {
        float c = clamp(charge);
        return TAP_HIT_RADIUS + (CHARGED_HIT_RADIUS - TAP_HIT_RADIUS) * c;
    }

    public static float damage(float charge) {
        return BASE_DAMAGE + (CHARGED_DAMAGE - BASE_DAMAGE) * clamp(charge);
    }

    public static int igniteSeconds(float charge) {
        return BASE_IGNITE_SECONDS + (int) (clamp(charge) * CHARGE_IGNITE_SECONDS);
    }

    /** 0 = ignite only the single block in front of the hit face; 1 = the 3x3x3 volume around it
     *  (support-filtered by the placement rules). Widens only past half charge. */
    public static int blockIgniteRadius(float charge) {
        return clamp(charge) > 0.5f ? 1 : 0;
    }

    /** Ticks the fireball lives: {@code ceil(RANGE / speed)} flying steps (the last one shortened)
     *  plus {@link #LIFE_MARGIN_TICKS} for the fizzle. */
    public static int lifeTicks(float charge) {
        return ProjectileMath.lifeTicksFor(RANGE, speed(charge), LIFE_MARGIN_TICKS);
    }

    static float clamp(float charge) {
        if (Float.isNaN(charge)) return 0f;
        return Math.max(0f, Math.min(1f, charge));
    }
}
