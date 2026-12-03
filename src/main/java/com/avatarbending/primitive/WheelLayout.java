package com.avatarbending.primitive;

/**
 * Geometry of the ability wheel. Pure: no Minecraft types. Offsets are in gui pixels relative to
 * the wheel centre, x to the right, y down. Slice 0 sits at 12 o'clock and slices run clockwise.
 *
 * <p>Up to {@link #MAX_SINGLE} items form one ring; more are split into an inner ring of
 * {@code n / 2} items and an outer ring with the rest. The inner ring never goes closer to the
 * centre than the centre panel needs. All distances scale with {@code scale} (see {@link #fit}).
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

    private final int n;
    private final double scale;
    private final int innerCount;
    private final int outerCount;
    private final double innerRadius;
    private final double outerRadius;
    private final double dead;

    public WheelLayout(int n, double scale) {
        this.n = Math.max(0, n);
        this.scale = scale;
        if (this.n <= MAX_SINGLE) {
            innerCount = this.n;
            outerCount = 0;
            innerRadius = Math.max(SINGLE_RADIUS, ringNeeded(innerCount));
            outerRadius = 0;
            dead = DEAD_SINGLE;
        } else {
            innerCount = this.n / 2;
            outerCount = this.n - innerCount;
            innerRadius = Math.max(INNER_RADIUS, ringNeeded(innerCount));
            outerRadius = Math.max(Math.max(OUTER_RADIUS, innerRadius + 2 * ICON_RADIUS + 12),
                    ringNeeded(outerCount));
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
        // The outer ring is staggered by half a step so icons nest between the inner ones.
        return (j + 0.5) / outerCount * Math.PI * 2 - Math.PI / 2;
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
        int count = outer ? outerCount : innerCount;
        int base = outer ? innerCount : 0;
        double angle = Math.atan2(dy, dx) + Math.PI / 2;
        if (outer) angle -= Math.PI / outerCount;
        double step = Math.PI * 2 / count;
        // Slice j is centred on j * step, so round to the nearest.
        long j = Math.round(angle / step);
        int idx = (int) (((j % count) + count) % count);
        return base + idx;
    }
}
