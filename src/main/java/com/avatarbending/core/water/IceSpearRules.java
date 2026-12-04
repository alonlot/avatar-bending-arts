package com.avatarbending.core.water;

/**
 * The numbers of #7 Ice Spear (Pakku firing on Katara; Katara's spear stopped an inch from Yon Rha;
 * the Northern Tribe's offshore spikes). Pure: no Minecraft types, JUnit-tested.
 */
public final class IceSpearRules {
    private IceSpearRules() {}

    public static final int DISC_COUNT = 5;
    public static final float DISC_SPREAD_DEGREES = 14f;
    public static final float DISC_SIZE = 0.35f;
    /** A spear frozen from one drawn block (no held mass). */
    public static final float SPEAR_SIZE = 0.45f;
    /** How far the iceberg spike can be called up beneath a target. */
    public static final double SPIKE_RANGE = 24;
    public static final float SPIKE_DAMAGE = 7f;
    /** The anchor spear is thrown and planted on the first surface within this reach. */
    public static final double ANCHOR_REACH = 16;

    /** Yaw offset of disc {@code index} of {@link #DISC_COUNT}: an even fan around the aim. */
    public static float discYawOffset(int index) {
        int i = Math.max(0, Math.min(DISC_COUNT - 1, index));
        return (i - (DISC_COUNT - 1) / 2f) * DISC_SPREAD_DEGREES;
    }

    /** The spire is at least this tall (blocks) at any hold, and this tall standing in deep water. */
    public static final int SPIRE_MIN = 4, SPIRE_FULL = 5, SPIRE_DEEP = 6;
    /** Water this deep under the target (blocks) lets the spire rise to its tallest. */
    public static final int DEEP_WATER = 2;

    /**
     * Hold L: the iceberg spire is a pointed stack 4 blocks tall, 5 at a full hold and 6 at a full hold standing in
     * deep water ({@code waterDepth} blocks of water under the target).
     */
    public static int spikeHeight(float charge, int waterDepth) {
        float c = Float.isFinite(charge) ? charge : 0f;
        if (c < 0.95f) return SPIRE_MIN;
        return waterDepth >= DEEP_WATER ? SPIRE_DEEP : SPIRE_FULL;
    }

    /**
     * How far the spire has tapered at block layer {@code y} of {@code height}: 0 = the 3x3 foot, 1 = a plus (centre and
     * four sides), 2 = the single-block shaft. The three widths each take a third of the height, so a 4-tall spire is
     * 3x3, 3x3, plus, 1x1 and a 6-tall one 3x3 x2, plus x2, 1x1 x2.
     */
    public static int taper(int height, int y) {
        int h = Math.max(1, height);
        return Math.max(0, Math.min(2, Math.max(0, y) * 3 / h));
    }

    /** The (dx, dz) cells of layer {@code y}: nine, five or one. */
    public static int[][] spireCells(int height, int y) {
        return switch (taper(height, y)) {
            case 0 -> new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
            case 1 -> new int[][] {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            default -> new int[][] {{0, 0}};
        };
    }

    /** The most blocks a spire of this height places: the edit budget of one cast. */
    public static int spireBlocks(int height) {
        int n = 0;
        for (int y = 0; y < Math.max(1, height); y++) n += spireCells(height, y).length;
        return n;
    }

    /** Upward throw of a creature the spike struck, blocks per tick: taller spikes throw higher. */
    public static double launch(int height) {
        return 0.55 + 0.15 * Math.max(0, Math.min(4, height));
    }

    /** A spear thrown from a held mass is as big as the mass, within [0.35, 1.2]. */
    public static float spearSize(float heldSize) {
        if (!Float.isFinite(heldSize)) return SPEAR_SIZE;
        return Math.max(0.35f, Math.min(1.2f, heldSize * 0.6f));
    }
}
