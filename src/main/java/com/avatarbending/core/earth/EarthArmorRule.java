package com.avatarbending.core.earth;

/**
 * Earth armor's numbers (earth spec #15): heavy fire resistance, reduced reach, attack speed and
 * pace ("great against fire, poor for offence because it limits range of motion"), tunneling's
 * heading, and meteor fall's landing force. Pure.
 */
public final class EarthArmorRule {
    public static final double ARMOR_BONUS = 10.0;
    /** Attack speed multiplier minus one (multiply-total modifier). */
    public static final double ATTACK_SPEED_FACTOR = -0.3;
    public static final double REACH_PENALTY = -1.0;
    public static final double SPEED_FACTOR = -0.1;
    public static final float FIRE_FACTOR = 0.25f;
    public static final int INTEGRITY_PER_BLOCK = 6;
    public static final int MAX_BLOCKS = 4;
    /** Open cells needed under the feet before a meteor fall can begin. */
    public static final int METEOR_MIN_DROP = 3;
    /** How far a bender's limbs reach in a clip while armoured (1 = unarmoured). */
    public static final float RANGE_WHILE_ARMOURED = 0.62f;
    /** Ticks the plates take to clap on after the cast (the plating clip's cross-chest beat). */
    public static final int ASSEMBLE_TICKS = 10;
    /** The plating clip (about 1.8 s) plays at full range; the reduced range only starts once it is over. */
    public static final int RANGE_DELAY_TICKS = 40;

    /** Tunneling: blocks per tick the bender drifts along the heading. */
    public static final double DRIFT = 0.3;
    /** Tunneling: the first ticks of a cast made from open ground are a dive into the floor. */
    public static final int DIVE_TICKS = 18;
    /** Tunneling: the dive goes on until the feet are this far below the surface the cast started on (the head
     *  then stays about a tenth of a block under it), so the swimmer is never seen half out of the ground. */
    public static final double DIVE_DEPTH = 2.9;
    /** Tunneling: the dive's heading, 55 degrees below the horizon. */
    public static final double DIVE_DOWN = 0.82;
    public static final double DIVE_ALONG = 0.57;
    /** Tunneling: the climb out of the earth, 53 degrees above the horizon. */
    public static final double CLIMB_UP = 0.8;
    public static final double CLIMB_ALONG = 0.6;
    /** Per-cast cap on blocks dug. */
    public static final int DEFAULT_DIG_CAP = 96;

    private EarthArmorRule() {}

    /** Fire damage that gets through the armor. */
    public static float fireTaken(float amount) {
        if (!Float.isFinite(amount) || amount <= 0f) return 0f;
        return amount * FIRE_FACTOR;
    }

    /** Integrity left after a fire hit of {@code incoming}: the absorbed part is spent. */
    public static float integrityAfter(float integrity, float incoming) {
        float absorbed = Float.isFinite(incoming) && incoming > 0f ? incoming - fireTaken(incoming) : 0f;
        return Math.max(0f, integrity - absorbed);
    }

    public static float meteorDamage(float fallDistance, float release) {
        float fall = Float.isFinite(fallDistance) ? Math.max(0f, fallDistance) : 0f;
        float r = Float.isFinite(release) ? Math.max(1f, Math.min(release, 3f)) : 1f;
        return Math.min(20f, 6f + 0.5f * fall) * r;
    }

    /**
     * Clip range scale for a bender who has worn the armour for {@code ticksWorn}: the plates take
     * {@link #RANGE_DELAY_TICKS} ticks to settle (the whole plating clip is exempt), then the
     * limbs reach only {@link #RANGE_WHILE_ARMOURED} of the way; eased in over 10 ticks.
     */
    public static float rangeScale(int ticksWorn) {
        int settled = ticksWorn - RANGE_DELAY_TICKS;
        if (settled <= 0) return 1f;
        float t = Math.min(1f, settled / 10f);
        return 1f + (RANGE_WHILE_ARMOURED - 1f) * t;
    }

    /** How big the plates are drawn {@code ticksWorn} ticks after the cast: 0 until they arrive, a clap-on overshoot, then 1. */
    public static float plateScale(float ticksWorn) {
        float t = (ticksWorn - ASSEMBLE_TICKS) / 4f;
        if (!(t > 0f)) return 0f;
        if (t >= 1f) return 1f + Math.max(0f, 0.12f * (1f - (t - 1f) / 2f));
        return t * 1.12f;
    }

    /**
     * The direction a tunneling bender swims this tick: {@code climbing} turns up out of the earth
     * (along {@code lookX/lookZ} flattened), {@code diving} turns down into it, otherwise the look.
     * Returns a unit vector {x, y, z}.
     */
    public static double[] heading(double lookX, double lookY, double lookZ, boolean diving, boolean climbing) {
        double flat = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double fx = flat < 1.0E-4 ? 0 : lookX / flat;
        double fz = flat < 1.0E-4 ? 0 : lookZ / flat;
        if (climbing) {
            return new double[]{fx * CLIMB_ALONG, CLIMB_UP, fz * CLIMB_ALONG};
        }
        if (diving && lookY > -DIVE_DOWN * 0.7) {
            return new double[]{fx * DIVE_ALONG, -DIVE_DOWN, fz * DIVE_ALONG};
        }
        double len = Math.sqrt(lookX * lookX + lookY * lookY + lookZ * lookZ);
        if (len < 1.0E-4) return new double[]{0, 0, 0};
        return new double[]{lookX / len, lookY / len, lookZ / len};
    }
}
