package com.avatarbending.core.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * The surface trace of earth tunneling (earth spec #15): a moving ground ripple of low dust and small
 * chunks on the surface right above a bender swimming under it, so the tunnel is seen from above.
 * Pure selection of the points of the bender's recent surface track that get the effect each tick.
 * Points are {@code {x, y, z}} (y = the surface the trace sits on); the history is oldest first.
 */
public final class TunnelTrace {
    private TunnelTrace() {}

    /** Most track points kept (the ripple is about two seconds long at the swim's drift). */
    public static final int HISTORY = 40;
    /** Spacing between ripple points along the track (blocks). */
    public static final double SPACING = 0.6;
    /** Ripple points marked each tick. */
    public static final int MAX_POINTS = 8;

    /** Adds {@code point} to {@code history}, dropping the oldest beyond {@link #HISTORY}. */
    public static void record(List<double[]> history, double[] point) {
        history.add(point);
        while (history.size() > HISTORY) history.remove(0);
    }

    /** Ripple points newest first: the head, then each older point at least {@code spacing} from the last chosen, up to {@code max}. */
    public static List<double[]> ripple(List<double[]> history, double spacing, int max) {
        List<double[]> out = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0 && out.size() < max; i--) {
            double[] p = history.get(i);
            if (out.isEmpty() || dist(out.get(out.size() - 1), p) >= spacing) out.add(p);
        }
        return out;
    }

    /** Small chunks that pop at ripple point {@code index} (0 = the head, over the bender): more at the head, none at the tail. */
    public static int chunksAt(int index) {
        if (index == 0) return 3;
        if (index <= 2) return 1;
        return 0;
    }

    /** Dust puffs at ripple point {@code index}: one everywhere, two at the head. */
    public static int dustAt(int index) {
        return index == 0 ? 2 : 1;
    }

    private static double dist(double[] a, double[] b) {
        double dx = a[0] - b[0], dz = a[2] - b[2];
        return Math.sqrt(dx * dx + dz * dz);
    }
}
