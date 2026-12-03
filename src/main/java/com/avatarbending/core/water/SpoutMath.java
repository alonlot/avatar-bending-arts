package com.avatarbending.core.water;

/**
 * Water Spout numbers (spec #11), pure: the height the water around the bender can lift, the drill's
 * bore depth, the maelstrom's pull and the coil of the spout's pillar.
 *
 * <p>Height: the hold asks for 3 to 12 blocks; the water around the base caps it - every
 * {@link #WATER_PER_BLOCK} source blocks lift one block of pillar (canon: a spout cannot rise on
 * water that is not there). Rain counts as {@link #RAIN_BONUS_WATER} blocks of water.
 */
public final class SpoutMath {
    public static final int WATER_PER_BLOCK = 3;
    public static final int MAX_HEIGHT = 12;
    public static final int RAIN_BONUS_WATER = 12;
    /** The tap's request; the hold raises it to {@link #MAX_HEIGHT}. */
    public static final int MIN_REQUEST = 3;
    /** The drill bores this many blocks deep (the struck block counts as the first). */
    public static final int DRILL_DEPTH = 4;
    /** Source blocks around the aimed point below which there is no maelstrom to raise. */
    public static final int MAELSTROM_MIN_WATER = 9;

    private SpoutMath() {}

    /** The height the hold asks for, before the water caps it ({@link #MIN_REQUEST} to {@link #MAX_HEIGHT}). */
    public static int requestedHeight(float charge) {
        float c = Float.isFinite(charge) ? Math.max(0f, Math.min(1f, charge)) : 0f;
        return MIN_REQUEST + Math.round((MAX_HEIGHT - MIN_REQUEST) * c);
    }

    /** The requested height, lowered to what {@code waterBlocks} of water can lift (0 when there is too little). */
    public static int cappedHeight(int requested, int waterBlocks) {
        int available = Math.max(0, waterBlocks) / WATER_PER_BLOCK;
        return Math.max(0, Math.min(MAX_HEIGHT, Math.min(requested, available)));
    }

    public static int height(int waterBlocks, float charge) {
        return cappedHeight(requestedHeight(charge), waterBlocks);
    }

    /** The funnel's rim height above the maelstrom's render origin (the water surface). */
    public static final double FUNNEL_RIM_Y = 0.45;
    /** How far the eye of the whirlpool sits below its rim (blocks). */
    public static final double FUNNEL_DEPTH = 0.85;
    /** White foam spiral ribbons turning inward on the funnel wall. */
    public static final int FUNNEL_FOAM_ARMS = 4;

    /** Height of the funnel wall at depth fraction {@code f} (0 = rim, 1 = eye): a cone that steepens toward the eye. */
    public static double funnelY(double f) {
        double c = Math.max(0, Math.min(1, f));
        return FUNNEL_RIM_Y - FUNNEL_DEPTH * Math.pow(c, 0.9);
    }

    /** The whirlpool's visible radius for {@code surfaceBlocks} of open water at its level: the pool's own size. */
    public static double maelstromRadius(int surfaceBlocks) {
        double r = Math.sqrt(Math.max(0, surfaceBlocks) / Math.PI) + 0.8;
        return Math.max(2.2, Math.min(5.5, r));
    }

    /** How far a maelstrom of visible radius {@code radius} reaches for bodies on the banks. */
    public static double maelstromReach(double radius) {
        return Math.min(8.0, radius + 2.5);
    }

    /**
     * The pull a maelstrom adds to a body {@code distance} blocks from its eye, in blocks per tick:
     * gentle at the rim, fierce near the eye, nothing outside the radius. The tangential swirl is
     * the same shape scaled down, so bodies spiral in instead of sliding straight.
     */
    public static double pull(double distance, double radius) {
        if (!(distance >= 0) || !(radius > 0) || distance > radius) return 0;
        double near = 1.0 - distance / radius;
        return 0.10 + 0.22 * near;
    }

    public static double swirl(double distance, double radius) {
        return pull(distance, radius) * 0.55;
    }

    /**
     * How far the pillar's coil winds around the lower body at height fraction {@code f} (0 base,
     * 1 top): a wide, fast coil at the base that tightens toward the top, in blocks of radius.
     */
    public static double coilRadius(double f) {
        double c = Math.max(0, Math.min(1, f));
        return 0.45 - 0.2 * c;
    }

    /** The pillar's own radius at fraction {@code f}: a flared foot, a waist and a swelling crown. */
    public static double pillarRadius(double f) {
        double c = Math.max(0, Math.min(1, f));
        double foot = 0.35 * Math.exp(-c * 9.0);
        double crown = 0.12 * Math.exp(-(1 - c) * 12.0);
        return 0.5 + foot + crown;
    }
}
