package com.avatarbending.core.water;

/**
 * #1 Stream the Water, pure: how many real source blocks one draw takes, and how big the held mass
 * grows. Master spec 5.4: water is moved, never made - the moon scales the mass's SIZE, it never
 * conjures extra blocks.
 */
public final class WaterStreamRules {
    /** A full hold draws this many blocks in one cast. */
    public static final int MAX_DRAW_BLOCKS = 3;

    private WaterStreamRules() {}

    /** A tap takes exactly one block, a full hold three: {@code 1 + round(2 * charge)}. NaN is a tap. */
    public static int blocksToDraw(float charge) {
        float c = Float.isNaN(charge) ? 0f : Math.max(0f, Math.min(1f, charge));
        return Math.min(MAX_DRAW_BLOCKS, 1 + Math.round(2f * c));
    }

    /**
     * The held mass's new volume after a draw that actually took {@code taken} blocks: the
     * previous volume plus what was taken, at least one (a skin / rain / condensation draw with no
     * world block still lifts one block's worth), capped at {@code maxVolume}.
     */
    public static int volumeAfterDraw(int previousVolume, int taken, int maxVolume) {
        int v = Math.max(0, previousVolume) + Math.max(1, taken);
        return Math.max(1, Math.min(Math.max(1, maxVolume), v));
    }

    /** Lunar attunement on the held mass: its size times the cast's construct scale (finite, >= 0.5). */
    public static float lunarSize(float baseSize, float constructScale) {
        float s = Float.isFinite(constructScale) ? Math.max(0.5f, constructScale) : 1f;
        return baseSize * s;
    }

    /**
     * Blocks that shift cannot put back (origin taken, out of the world, budget spent) go to the
     * water skin: {@code volume - returned}, never negative.
     */
    public static int leftoverAfterReturn(int volume, int returnedBlocks) {
        return Math.max(0, volume - Math.max(0, returnedBlocks));
    }
}
