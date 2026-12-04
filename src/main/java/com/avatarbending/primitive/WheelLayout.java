package com.avatarbending.primitive;

/**
 * Geometry of the ability wheel. Pure: no Minecraft types. Offsets are in gui pixels relative to
 * the wheel centre, x to the right, y down. Slice 0 sits at 12 o'clock and slices run clockwise.
 *
 * <p>Up to {@link #MAX_SINGLE} items form one ring. More items also use one ring when it fits the
 * screen (see {@link #fitted}); otherwise they are split into an inner ring of {@code ceil(n / 2)}
 * and an outer ring with the rest, staggered by half an inner step so they interleave. The inner
 * ring never goes closer to the centre than the centre panel needs.
 */
public final class WheelLayout {
    public static final int MAX_SINGLE = 10;
    public static final double ICON_RADIUS = 16;
    public static final double SINGLE_RADIUS = 100;
    public static final double INNER_RADIUS = 96;
    public static final double OUTER_RADIUS = 140;
    /** Radius of the dead zone that holds the centre panel, for a single ring and for two. */
    public static final double DEAD_SINGLE = 74;
    public static final double DEAD_DOUBLE = 70;
    /** Gap kept between hover-enlarged neighbours in a single ring. */
    public static final double HOVER_GAP = 6;
    /** Largest radius a single ring of many icons is spread to. */
    public static final double MAX_SINGLE_RING = 150;

    private final int n;
    private final double scale;
    private final int innerCount;
    private final int outerCount;
    private final double innerRadius;
    private final double outerRadius;
    private final double dead;

    public WheelLayout(int n, double scale) {
        this(n, scale, 0);
    }

    /** {@code singleRadius > 0} forces one ring of that radius (gui px, unscaled by {@code scale}). */
    private WheelLayout(int n, double scale, double singleRadius) {
        this.n = Math.max(0, n);
        this.scale = scale;
        if (singleRadius > 0 || this.n <= MAX_SINGLE) {
            innerCount = this.n;
            outerCount = 0;
            innerRadius = singleRadius > 0 ? singleRadius
                    : Math.max(SINGLE_RADIUS, ringNeeded(innerCount));
            outerRadius = 0;
            dead = DEAD_SINGLE;
        } else {
            innerCount = (this.n + 1) / 2;
            outerCount = this.n - innerCount;
            innerRadius = Math.max(INNER_RADIUS, ringNeeded(innerCount));
            outerRadius = Math.max(OUTER_RADIUS, innerRadius + 2 * ICON_RADIUS + 12);
            dead = DEAD_DOUBLE;
        }
    }

    /** Smallest radius at which {@code k} icons keep a 2 px gap (unscaled). */
    private static double ringNeeded(int k) {
        if (k < 2) return 0;
        return (ICON_RADIUS + 1) / Math.sin(Math.PI / k);
    }

    /** The largest scale (at most 1) at which the whole wheel fits in {@code halfExtent} px. */
    public static double fit(int n, double halfExtent) {
        double extent = new WheelLayout(n, 1).outerExtent();
        return Math.max(0.4, Math.min(1.0, halfExtent / extent));
    }

    /**
     * The layout for {@code n} items on a screen whose usable half extent (radius to the icon
     * centres) is {@code halfExtent} gui px: one ring when its arcs fit with hovered icons clear of
     * each other and the centre panel, else two balanced rings scaled by {@link #fit}.
     */
    public static WheelLayout fitted(int n, double halfExtent) {
        if (n > MAX_SINGLE && halfExtent >= INNER_RADIUS
                && 2 * Math.PI * halfExtent / n >= 2 * ICON_RADIUS * 1.25 + HOVER_GAP) {
            return new WheelLayout(n, 1, Math.min(halfExtent, MAX_SINGLE_RING));
        }
        return new WheelLayout(n, fit(n, halfExtent));
    }

    /** Distance from the centre to the outside of the outermost (hover-enlarged) icon, scale 1. */
    public double outerExtent() {
        double r = outerCount > 0 ? outerRadius : innerRadius;
        return (r + ICON_RADIUS * 1.25 + 4) / scale;
    }

    public int count() { return n; }
    public double scale() { return scale; }
    public double iconRadius() { return ICON_RADIUS * scale; }
    public double deadZone() { return dead * scale; }
    public int innerCount() { return innerCount; }
    public int outerCount() { return outerCount; }
    public boolean isOuter(int i) { return i >= innerCount; }

    private double angleOf(int i) {
        if (i < innerCount) return (double) i / innerCount * Math.PI * 2 - Math.PI / 2;
        int j = i - innerCount;
        // The outer ring uses the inner step, staggered by half of it, so icons nest between.
        return (j + 0.5) / innerCount * Math.PI * 2 - Math.PI / 2;
    }

    private double radiusOf(int i) { return (i < innerCount ? innerRadius : outerRadius) * scale; }

    /** Offset {x, y} of slice i's centre from the wheel centre. */
    public double[] centre(int i) {
        double a = angleOf(i);
        double r = radiusOf(i);
        return new double[] {Math.cos(a) * r, Math.sin(a) * r};
    }

    /** The slice under an offset from the centre, or -1 in the dead zone (or with no items). */
    public int hit(double dx, double dy) {
        if (n == 0) return -1;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < dead * scale) return -1;
        boolean outer = outerCount > 0 && dist >= (innerRadius + outerRadius) / 2 * scale;
        int base = outer ? innerCount : 0;
        double angle = Math.atan2(dy, dx) + Math.PI / 2;
        double step = Math.PI * 2 / innerCount;
        if (outer) angle -= step / 2;
        // Slice j is centred on j * step, so round to the nearest.
        double t = angle / step;
        long j = Math.round(t);
        int idx = (int) (((j % innerCount) + innerCount) % innerCount);
        if (outer && idx >= outerCount) idx = t < j ? outerCount - 1 : 0; // the odd-n gap
        return base + idx;
    }
}
