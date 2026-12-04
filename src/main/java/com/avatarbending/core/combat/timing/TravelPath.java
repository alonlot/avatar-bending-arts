package com.avatarbending.core.combat.timing;

import java.util.ArrayList;
import java.util.List;

/**
 * A front that moves along a polyline at a fixed speed, so a damaging shape reaches each point of its path on the
 * tick the front gets there instead of all in one tick (spec 1.2). Shots cross a 10-15 block gap in 4-8 ticks:
 * {@value #MIN_SPEED} to {@value #MAX_SPEED} blocks per tick. Pure: points are plain {@code double[3]} arrays.
 */
public final class TravelPath {
    public static final double MIN_SPEED = 1.5;
    public static final double MAX_SPEED = 3.0;

    /** The part of the path the front crossed in one tick: arc lengths {@code from..to} and the end points. */
    public record Segment(double from, double to, double[] start, double[] end) {
        public double length() { return to - from; }
    }

    private final double[][] points;
    private final double[] cumulative;
    private final double speed;
    private double front;

    /**
     * @param points at least two distinct points along the path
     * @param speed  blocks per tick, clamped to {@link #MIN_SPEED}..{@link #MAX_SPEED}
     */
    public TravelPath(double[][] points, double speed) {
        if (points == null || points.length < 2) throw new IllegalArgumentException("need two points");
        this.points = points;
        this.speed = Math.max(MIN_SPEED, Math.min(MAX_SPEED, speed));
        this.cumulative = new double[points.length];
        for (int i = 1; i < points.length; i++) {
            cumulative[i] = cumulative[i - 1] + dist(points[i - 1], points[i]);
        }
        if (cumulative[points.length - 1] <= 0) throw new IllegalArgumentException("zero length path");
    }

    public double speed() { return speed; }

    public double totalLength() { return cumulative[points.length - 1]; }

    /** Distance the front has travelled so far. */
    public double front() { return front; }

    public boolean finished() { return front >= totalLength(); }

    /** Whole ticks the front needs to reach the end from the start. */
    public int ticksToEnd() { return (int) Math.ceil(totalLength() / speed); }

    /** Advances one tick; null once the front is at the end (nothing new crossed). */
    public Segment advance() {
        if (finished()) return null;
        double from = front;
        front = Math.min(totalLength(), front + speed);
        return new Segment(from, front, pointAt(from), pointAt(front));
    }

    /** The point at arc length {@code s} (clamped to the path). */
    public double[] pointAt(double s) {
        double d = Math.max(0, Math.min(totalLength(), s));
        int i = 1;
        while (i < points.length - 1 && cumulative[i] < d) i++;
        double segLen = cumulative[i] - cumulative[i - 1];
        double t = segLen <= 0 ? 0 : (d - cumulative[i - 1]) / segLen;
        double[] a = points[i - 1];
        double[] b = points[i];
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t};
    }

    /** The segments every tick would report, from a fresh front (for tests and previews). */
    public static List<Segment> allSegments(double[][] points, double speed) {
        TravelPath p = new TravelPath(points, speed);
        List<Segment> out = new ArrayList<>();
        for (Segment s = p.advance(); s != null; s = p.advance()) out.add(s);
        return out;
    }

    private static double dist(double[] a, double[] b) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}
