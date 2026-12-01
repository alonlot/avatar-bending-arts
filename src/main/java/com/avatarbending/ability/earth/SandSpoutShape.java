package com.avatarbending.ability.earth;

/**
 * The numbers behind Sand Spout's ridden column that the server, the particles and the renderer
 * must agree on: how tall a ride is for a charge, and how wide the funnel is at each height.
 */
public final class SandSpoutShape {
    /** The tallest any spout may stand, in blocks. */
    public static final float MAX_HEIGHT = 12f;
    /** A just-held ride stands this tall (blocks)... */
    public static final float RIDE_MIN = 4f;
    /** ...and a full hold adds this much more. */
    public static final float RIDE_SPAN = 3f;
    /** Funnel diameter at the foot and at the top under the rider's feet, in blocks. */
    public static final float FOOT_WIDTH = 0.45f;
    public static final float TOP_WIDTH = 1.2f;

    private SandSpoutShape() {}

    /** Height of the ridden spout for a hold {@code charge} (0..1) and a Jing {@code release} multiplier. */
    public static float rideHeight(float charge, float release) {
        float c = Float.isFinite(charge) ? Math.max(0f, Math.min(1f, charge)) : 0f;
        float boost = Float.isFinite(release) ? Math.max(1f, Math.min(2f, release)) : 1f;
        return Math.min(MAX_HEIGHT, (RIDE_MIN + RIDE_SPAN * c) * boost);
    }

    /**
     * Diameter of the funnel at fraction {@code f} (0 foot .. 1 top) of its height: narrow at the
     * foot, flaring ever faster toward the top where the rider's feet stand on it.
     */
    public static float width(float f) {
        float g = Math.max(0f, Math.min(1f, f));
        return FOOT_WIDTH + (TOP_WIDTH - FOOT_WIDTH) * (float) Math.pow(g, 1.7);
    }
}
