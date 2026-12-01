package com.avatarbending.core.water;

/**
 * #2 Water Bullet, pure: which shot an input makes and how big it is (spec section 2 row 2).
 * <ul>
 *   <li>L: the held mass (or one freshly drawn block) is driven out as a {@link Shot#BULLET};</li>
 *   <li>hold L: a {@link Shot#BLAST} - scaled up, wave-like, knockback;</li>
 *   <li>R: thrown frozen, a {@link Shot#ICE_SLUG}; L with a held mass that is already ice throws
 *       the slug too (Pakku: freeze, then throw);</li>
 *   <li>shift: the cheap {@link Shot#SNOWBALL} (the snow gate is {@link WaterCastRules}).</li>
 * </ul>
 */
public final class WaterBulletRules {
    public enum Shot {
        BULLET(false), BLAST(false), ICE_SLUG(true), SNOWBALL(true);

        private final boolean ice;

        Shot(boolean ice) { this.ice = ice; }

        /** Leaves the hands as ice. */
        public boolean ice() { return ice; }
    }

    /** The input that was pressed (the three variants of the family). */
    public enum Input { L, R, SHIFT }

    /** Size of a bullet made from one freshly drawn block, before the moon. */
    public static final float DRAWN_SIZE = 0.6f;
    public static final float BLAST_SCALE = 1.8f;
    public static final float SNOWBALL_SIZE = 0.4f;
    public static final float MIN_SIZE = 0.1f;
    public static final float MAX_SIZE = 4f;

    private WaterBulletRules() {}

    public static Shot shotFor(Input input, boolean heldMassIsIce, boolean charged) {
        return switch (input) {
            case SHIFT -> Shot.SNOWBALL;
            case R -> Shot.ICE_SLUG;
            case L -> heldMassIsIce ? Shot.ICE_SLUG : charged ? Shot.BLAST : Shot.BULLET;
        };
    }

    /**
     * The projectile's size: the held mass's size (or {@link #DRAWN_SIZE} x the moon's construct
     * scale when nothing is held - pass a non-positive or NaN {@code heldSize}), times
     * {@link #BLAST_SCALE} for a blast; a snowball is always small. Clamped to the construct range.
     */
    public static float size(Shot shot, float heldSize, float constructScale) {
        if (shot == Shot.SNOWBALL) return SNOWBALL_SIZE;
        float scale = Float.isFinite(constructScale) ? Math.max(0.5f, constructScale) : 1f;
        float base = Float.isFinite(heldSize) && heldSize > 0f ? heldSize : DRAWN_SIZE * scale;
        if (shot == Shot.BLAST) base *= BLAST_SCALE;
        return Math.max(MIN_SIZE, Math.min(MAX_SIZE, base));
    }

    /**
     * A bigger mass hits harder: {@code 0.85 + 0.2 * size}, between 1 and 1.6 (a one-block bullet
     * is 1; a full eight-block mass about 1.35; a big blast tops out at 1.6).
     */
    public static float massFactor(float size) {
        float s = Float.isFinite(size) ? size : 0f;
        return Math.max(1f, Math.min(1.6f, 0.85f + 0.2f * s));
    }
}
