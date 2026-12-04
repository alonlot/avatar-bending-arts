package com.avatarbending.core.water;

/**
 * The timing and shape of the source-draw effect, the ribbon of water that runs from where a water
 * ability took its water (a pond block, the skin, a plant, the rain) to the bender's hands. Pure:
 * no Minecraft types, so both the server (timing) and the client (shape) use the same rules.
 *
 * <p>Timing: the draw takes 0.3 to 0.6 s depending on how far the source is (up to the 8 block draw
 * radius). It plays inside the existing windup and arrives at the release tick. When the windup is
 * shorter than the draw, the draw starts at the press and is compressed so it still arrives on the
 * release tick; a cast is never delayed by it.
 */
public final class SourceDrawRules {
    /** 0.3 s: a source at the bender's feet. */
    public static final int MIN_TRAVEL_TICKS = 6;
    /** 0.6 s: a source at the edge of the draw radius. */
    public static final int MAX_TRAVEL_TICKS = 12;
    /** The farthest source a draw reaches (matches {@code WaterSources.DRAW_RADIUS}). */
    public static final double DRAW_RADIUS = 8.0;
    /** The shortest a compressed draw may be. */
    public static final int MIN_COMPRESSED_TICKS = 3;
    /**
     * The ribbon does not outlive its arrival: its tail runs up the path ({@link #tailFraction}) and the
     * last of it is drawn into the hands ON the release tick, so nothing is left over the strike.
     */
    public static final int FADE_TICKS = 0;
    /** The ribbon's front reaches the hands after this share of the travel; from then it connects both ends. */
    public static final double HEAD_FRACTION = 0.5;
    /** The surface swells (or the pouch opens) for this many ticks before the ribbon lifts off. */
    public static final int PRELUDE_TICKS = 3;
    /** At most this many extra source points (plants) travel in one message. */
    public static final int MAX_EXTRA_POINTS = 12;
    /** Ribbon thickness range in blocks (full width). */
    public static final double MIN_THICKNESS = 0.3;
    public static final double MAX_THICKNESS = 0.5;

    /**
     * The held draw (a charge ability whose hold starts the stream, e.g. the whip): 0.65 s at the feet up to
     * 0.8 s at the draw radius, so the stream is a body that spans several frames of a 10 fps strip and is
     * long done before any strike.
     */
    public static final int CHARGE_MIN_TRAVEL_TICKS = 13;
    public static final int CHARGE_MAX_TRAVEL_TICKS = 16;
    /** A held draw's ribbon is this much thicker than a cast draw's (0.5 to 0.8 block), so it reads at strip scale. */
    public static final double BOLD_SCALE = 1.6;

    private SourceDrawRules() {}

    /** Ticks a held draw takes from the source to the hands (13 at the feet up to 16 at {@link #DRAW_RADIUS}). */
    public static int chargeTravelTicks(double distance) {
        double d = Double.isNaN(distance) ? DRAW_RADIUS : Math.max(0.0, Math.min(DRAW_RADIUS, distance));
        return (int) Math.round(CHARGE_MIN_TRAVEL_TICKS + (CHARGE_MAX_TRAVEL_TICKS - CHARGE_MIN_TRAVEL_TICKS) * (d / DRAW_RADIUS));
    }

    /** Whether a draw of {@code travel} ticks is a held draw (longer than any cast draw), drawn bold. */
    public static boolean isHeldDraw(int travel) { return travel > MAX_TRAVEL_TICKS; }

    /** Full ribbon thickness: {@link #thickness} for a cast draw, {@link #BOLD_SCALE} times that for a held draw. */
    public static double thickness(double distance, int travel) {
        return thickness(distance) * (isHeldDraw(travel) ? BOLD_SCALE : 1.0);
    }

    /** Ticks the water takes from the source to the hands: 6 at the feet up to 12 at {@link #DRAW_RADIUS}. */
    public static int travelTicks(double distance) {
        double d = Double.isNaN(distance) ? DRAW_RADIUS : Math.max(0.0, Math.min(DRAW_RADIUS, distance));
        return (int) Math.round(MIN_TRAVEL_TICKS + (MAX_TRAVEL_TICKS - MIN_TRAVEL_TICKS) * (d / DRAW_RADIUS));
    }

    /**
     * The travel actually used: {@code travel} when the windup is long enough (or there is none), else
     * compressed to the windup so the water still arrives on the release tick.
     *
     * @param releaseTicks ticks from the press to the release tick; 0 when the ability acts at once
     */
    public static int effectiveTravel(int travel, int releaseTicks) {
        if (releaseTicks <= 0 || releaseTicks >= travel) return travel;
        return Math.max(MIN_COMPRESSED_TICKS, releaseTicks);
    }

    /** Ticks to wait after the press before the draw starts, so that it ends on the release tick. */
    public static int startDelay(int travel, int releaseTicks) {
        return Math.max(0, releaseTicks - travel);
    }

    /**
     * A point on the curve from the source to the hands, {@code t} 0..1: a quadratic bend that leaves
     * the source going UP and comes in to the hands from above ("curving up and in").
     * {@code t = 0} is exactly the source and {@code t = 1} exactly the hands.
     */
    public static double[] point(double[] source, double[] hand, double t) {
        double len = Math.sqrt(sq(hand[0] - source[0]) + sq(hand[1] - source[1]) + sq(hand[2] - source[2]));
        double[] c = {
                source[0] + (hand[0] - source[0]) * 0.3,
                Math.max(source[1], hand[1]) + 0.7 + 0.18 * len,
                source[2] + (hand[2] - source[2]) * 0.3};
        double u = Math.max(0.0, Math.min(1.0, t)), v = 1.0 - u;
        return new double[] {
                v * v * source[0] + 2 * v * u * c[0] + u * u * hand[0],
                v * v * source[1] + 2 * v * u * c[1] + u * u * hand[1],
                v * v * source[2] + 2 * v * u * c[2] + u * u * hand[2]};
    }

    /** {@code n} points (flattened x,y,z) along the curve, from position {@code from} to {@code to} (each 0..1). */
    public static double[] path(double[] source, double[] hand, double from, double to, int n) {
        double[] out = new double[n * 3];
        for (int i = 0; i < n; i++) {
            double t = n == 1 ? to : from + (to - from) * i / (n - 1);
            double[] p = point(source, hand, t);
            out[i * 3] = p[0];
            out[i * 3 + 1] = p[1];
            out[i * 3 + 2] = p[2];
        }
        return out;
    }

    /**
     * How far along the curve the ribbon's front is {@code age} ticks after it lifts off (0 at the
     * source, 1 at the hands): it reaches the hands after {@link #HEAD_FRACTION} of the travel and
     * stays connected until it fades.
     */
    public static double headFraction(double age, int travel) {
        if (age <= 0) return 0.0;
        double reach = Math.max(1.0, travel * HEAD_FRACTION);
        double x = Math.min(1.0, age / reach);
        return x * x * (3 - 2 * x);
    }

    /**
     * How far along the curve the ribbon's tail (the source end) is {@code age} ticks after lift-off: at
     * the source until the head has reached the hands, then it runs up the path and is at the hands
     * (1.0) exactly when the travel is over, so the ribbon is consumed into the hands by the release tick.
     */
    public static double tailFraction(double age, int travel) {
        double reach = Math.max(1.0, travel * HEAD_FRACTION);
        double span = Math.max(1.0, travel - reach);
        if (age <= reach) return 0.0;
        double x = Math.min(1.0, (age - reach) / span);
        return x * x * (3 - 2 * x);
    }

    /** Opacity 0..1: full until the water has arrived (the tail has eaten the ribbon by then), then gone. */
    public static double fade(double age, int travel) {
        return age < travel + FADE_TICKS ? 1.0 : 0.0;
    }

    /** Full ribbon thickness in blocks: thicker for a nearer source, kept within 0.3 to 0.5. */
    public static double thickness(double distance) {
        double k = Math.max(0.0, Math.min(1.0, distance / DRAW_RADIUS));
        return MIN_THICKNESS + (MAX_THICKNESS - MIN_THICKNESS) * (1.0 - 0.5 * k);
    }

    /** Whether the draw is over (nothing left to draw) {@code age} ticks after it lifted off. */
    public static boolean finished(double age, int travel) {
        return age >= travel + FADE_TICKS;
    }

    private static double sq(double v) { return v * v; }
}
