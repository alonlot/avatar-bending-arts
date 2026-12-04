package com.avatarbending.core.earth;

/**
 * Pure layout rules for the outward surge's two big looks (no Minecraft types, so they are unit tested).
 *
 * <ul>
 *   <li>The Dai Li palisade: on a Jing-full release the surge's crest is a fence of {@link #PLANKS} thin upright
 *       planks (about 1.0 across x 2.0 tall x {@link #DEPTH} deep, heights {@link #HEIGHTS}), pointed and jagged
 *       at the top, leaning {@link #LEAN_DEG} degrees forward and standing side by side across the path. The plain
 *       tap keeps the low three-crest surge.</li>
 *   <li>A loose source (gravel, sand, coal, soul sand) is drawn as a forward-leaning sheet of block particles
 *       {@link #SHEET_MIN_HEIGHT}..{@link #SHEET_MAX_HEIGHT} blocks high instead of tilted blocks.</li>
 * </ul>
 */
public final class EarthWavePalisade {
    /** A release at or above this (Jing full, {@link JingMeter#FULL_RELEASE_MULTIPLIER}) draws the palisade. */
    public static final float MIN_RELEASE = JingMeter.FULL_RELEASE_MULTIPLIER;
    public static final int PLANKS = 5;
    /** Centre-to-centre spacing across the path, and the drawn width of one plank, blocks. */
    public static final float SPACING = 1.0f;
    public static final float WIDTH = 0.96f;
    public static final float DEPTH = 0.35f;
    public static final float LEAN_DEG = 20f;
    /** Plank heights across the fence (1.6 to 2.2), jagged on purpose: no two neighbours alike. */
    public static final float[] HEIGHTS = {1.8f, 2.2f, 1.6f, 2.1f, 1.9f};
    /** How far (across) a plank's point sits off its centre, blocks, in units of {@link #WIDTH} / 2. */
    private static final float[] TIP_SHIFT = {-0.35f, 0.3f, 0.4f, -0.25f, 0.2f};
    /** Ticks the planks take to stand up out of the ground when the crest leaves. */
    public static final int RISE_TICKS = 4;
    /** Half the width the fence covers, plus a margin: what the palisade strikes, blocks. */
    public static final double REACH_HALF = PLANKS * SPACING / 2.0 + 0.4;

    public static final float SHEET_MIN_HEIGHT = 3.0f;
    public static final float SHEET_MAX_HEIGHT = 4.0f;
    /** Forward lean of the particle sheet, degrees off vertical. */
    public static final float SHEET_LEAN_DEG = 28f;

    private EarthWavePalisade() {}

    public static boolean isPalisade(float release) {
        return Float.isFinite(release) && release >= MIN_RELEASE - 1.0E-4f;
    }

    /** Across-the-path offset of plank {@code i}'s centre from the fence's centre, blocks. */
    public static float offset(int i) {
        return (i - (PLANKS - 1) / 2f) * SPACING;
    }

    public static float height(int i) {
        return HEIGHTS[Math.floorMod(i, HEIGHTS.length)];
    }

    /** Across offset of plank {@code i}'s point from its centre line, blocks (the jagged tops). */
    public static float tipShift(int i) {
        return TIP_SHIFT[Math.floorMod(i, TIP_SHIFT.length)] * WIDTH / 2f;
    }

    /** Share (0..1) of full height at {@code age} ticks: the plank stands up out of the ground. */
    public static float rise(float age) {
        float t = Math.max(0f, Math.min(1f, age / RISE_TICKS));
        return 0.25f + 0.75f * (1f - (1f - t) * (1f - t));
    }

    /** Where the top of plank {@code i} sits ahead of its foot because of the lean, blocks. */
    public static float topLean(int i) {
        return (float) (height(i) * Math.sin(Math.toRadians(LEAN_DEG)));
    }

    /** True when {@code blockPath} (a vanilla block path) is a loose source drawn as a block-particle sheet. */
    public static boolean isLoose(String blockPath) {
        if (blockPath == null) return false;
        return blockPath.equals("gravel") || blockPath.equals("sand") || blockPath.equals("red_sand")
                || blockPath.equals("soul_sand") || blockPath.equals("soul_soil") || blockPath.equals("coal_block")
                || blockPath.equals("coal_ore") || blockPath.equals("deepslate_coal_ore")
                || blockPath.equals("suspicious_sand") || blockPath.equals("suspicious_gravel");
    }

    /** Height of the particle sheet's {@code layer}-th row out of {@code layers} (3 to 4 blocks overall). */
    public static float sheetLayerHeight(int layer, int layers) {
        if (layers <= 1) return SHEET_MIN_HEIGHT;
        float top = SHEET_MAX_HEIGHT - 0.25f;
        return 0.4f + (top - 0.4f) * layer / (layers - 1);
    }

    /** Forward shift of a sheet row at {@code height}: the sheet leans over like a breaking wave. */
    public static float sheetForward(float height) {
        return (float) (height * Math.tan(Math.toRadians(SHEET_LEAN_DEG)));
    }
}
