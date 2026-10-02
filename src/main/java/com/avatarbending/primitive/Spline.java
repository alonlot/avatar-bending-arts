package com.avatarbending.primitive;

import java.util.List;

/**
 * A Catmull-Rom spline through 2+ control points, with a width taper for ribbon meshes (fire
 * whips, water arcs, air currents - master spec section 6, Layer 2). Pure maths: no Minecraft
 * types, so both the curve and the taper are unit-testable without a game.
 */
public class Spline {
    private final List<double[]> points;

    public Spline(List<double[]> controlPoints) {
        if (controlPoints.size() < 2) throw new IllegalArgumentException("need at least 2 points");
        this.points = controlPoints;
    }

    /** @param t in [0,1], clamped. @return {x,y,z} on the spline. */
    public double[] pointAt(float t) {
        return pointAt(t, new double[3]);
    }

    /**
     * Allocation-free form of {@link #pointAt(float)}: writes {x,y,z} into {@code out} and
     * returns it (Plan 1D task F4 - ribbons are evaluated every frame).
     */
    public double[] pointAt(float t, double[] out) {
        float ct = Math.max(0f, Math.min(1f, t));
        int segments = points.size() - 1;
        float scaled = ct * segments;
        int i = Math.min(segments - 1, (int) Math.floor(scaled));
        float localT = scaled - i;

        double[] p0 = points.get(Math.max(0, i - 1));
        double[] p1 = points.get(i);
        double[] p2 = points.get(Math.min(points.size() - 1, i + 1));
        double[] p3 = points.get(Math.min(points.size() - 1, i + 2));

        out[0] = catmullRom(p0[0], p1[0], p2[0], p3[0], localT);
        out[1] = catmullRom(p0[1], p1[1], p2[1], p3[1], localT);
        out[2] = catmullRom(p0[2], p1[2], p2[2], p3[2], localT);
        return out;
    }

    /** Tapers to zero at both ends, near {@code maxWidth} in the middle - a whip has a body and a tip. */
    public double widthAt(float t, double maxWidth) {
        float ct = Math.max(0f, Math.min(1f, t));
        double taper = Math.sin(Math.PI * ct); // 0 at t=0 and t=1, 1 at t=0.5
        return maxWidth * taper;
    }

    private static double catmullRom(double p0, double p1, double p2, double p3, float t) {
        double t2 = t * t;
        double t3 = t2 * t;
        return 0.5 * ((2 * p1)
                + (-p0 + p2) * t
                + (2 * p0 - 5 * p1 + 4 * p2 - p3) * t2
                + (-p0 + 3 * p1 - 3 * p2 + p3) * t3);
    }

    public List<double[]> controlPoints() { return points; }
}
