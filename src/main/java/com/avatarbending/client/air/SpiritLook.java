package com.avatarbending.client.air;

/**
 * The numbers of the projected spirit's look ({@link SpiritProjectionRenderer}); pure, so a test pins them.
 * The spirit is a full-size (1:1) copy of its owner: a saturated sky-blue, clearly see-through, glowing figure.
 */
public final class SpiritLook {
    private SpiritLook() {}

    /** CONSTANT: the figure is drawn at the owner's own size, never scaled down. */
    public static final float SCALE = 1.0f;
    /** CONSTANT: the silhouette texture is plain white (NativeImage ABGR), so the tint alone colours the body. */
    public static final int SILHOUETTE_ABGR = 0xFFFFFFFF;
    /** CONSTANT: the body tint, a saturated sky blue, and its alpha (the world shows through). */
    public static final float R = 0.35f, G = 0.65f, B = 1.0f, ALPHA = 0.6f;
    /** CONSTANT: the blue outline and halo shells (colour, alpha). */
    public static final float[] OUTLINE = {0.30f, 0.60f, 1.0f, 0.7f};
    public static final float[] HALO = {0.35f, 0.65f, 1.0f, 0.3f};
    /** CONSTANT: the owner's skin added lightly on top (blue). */
    public static final float[] SKIN = {0.18f, 0.40f, 0.72f};
    /** CONSTANT: server ticks between two glow motes rising off the spirit. */
    public static final int MOTE_EVERY = 3;
}
