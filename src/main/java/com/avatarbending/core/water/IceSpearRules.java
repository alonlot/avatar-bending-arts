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

    /** Hold L: a held charge raises two-block spikes, a full hold three. */
    public static int spikeHeight(float charge) {
        float c = Float.isFinite(charge) ? charge : 0f;
        return c >= 0.95f ? 3 : 2;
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
