package com.avatarbending.primitive.vfx;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Branching jagged lightning, element neutral (lightning, energy arcs, spirit sparks). The main
 * channel is built by midpoint displacement: each pass splits every segment and pushes the
 * midpoint sideways by up to {@code jaggedness} times the segment's length, so the bolt is jagged
 * at every scale. Forks leave the main channel at random points, head off at an angle in the
 * channel's general direction, and are themselves jagged (one level of sub-forks). The same seed
 * always gives the same bolt; the renderer changes the seed every few ticks to make it crackle.
 * Pure, no Minecraft types.
 */
public final class BoltPaths {

    /** One channel: {@code n} points as {@code n*3} coordinates and a width relative to the main channel. */
    public record Channel(double[] points, int n, float width, int depth) {}

    private BoltPaths() {}

    /**
     * @param passes     midpoint-displacement passes; the main channel gets {@code 2^passes + 1} points
     * @param forkChance chance per main-channel point (excluding ends) of a fork
     */
    public static List<Channel> generate(double ax, double ay, double az, double bx, double by, double bz,
                                         long seed, int passes, double jaggedness, double forkChance) {
        return generate(ax, ay, az, bx, by, bz, seed, passes, jaggedness, forkChance, Double.POSITIVE_INFINITY);
    }

    /**
     * As above for a long bolt that must stay close to its straight line: the main path strays at most about
     * {@code maxOffset} blocks sideways (many small kinks, no big humps) and {@code forks} branches (about
     * {@code maxForkLength} blocks long) leave it at evenly spread points.
     */
    public static List<Channel> generateDirect(double ax, double ay, double az, double bx, double by, double bz,
                                               long seed, int passes, double jaggedness, double maxOffset,
                                               int forks, double maxForkLength) {
        SplittableRandom rng = new SplittableRandom(seed);
        List<Channel> out = new ArrayList<>();
        double[] main = jagged(ax, ay, az, bx, by, bz, Math.max(0, Math.min(8, passes)), jaggedness, rng, maxOffset);
        int n = main.length / 3;
        out.add(new Channel(main, n, 1f, 0));
        double len = Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az));
        for (int k = 0; k < forks && n > 4; k++) {
            int i = (int) Math.round((n - 1) * (k + 0.3 + rng.nextDouble() * 0.4) / forks);
            i = Math.max(1, Math.min(n - 2, i));
            fork(out, main, i, n, len, rng, passes, jaggedness, 1, maxForkLength);
        }
        return out;
    }

    /** As above, with every fork capped at {@code maxForkLength} blocks (a long bolt's branches stay short). */
    public static List<Channel> generate(double ax, double ay, double az, double bx, double by, double bz,
                                         long seed, int passes, double jaggedness, double forkChance,
                                         double maxForkLength) {
        SplittableRandom rng = new SplittableRandom(seed);
        List<Channel> out = new ArrayList<>();
        double[] main = jagged(ax, ay, az, bx, by, bz, Math.max(0, Math.min(8, passes)), jaggedness, rng);
        int n = main.length / 3;
        out.add(new Channel(main, n, 1f, 0));
        double len = Math.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay) + (bz - az) * (bz - az));
        for (int i = 1; i < n - 1; i++) {
            if (rng.nextDouble() >= forkChance) continue;
            fork(out, main, i, n, len, rng, passes, jaggedness, 1, maxForkLength);
        }
        return out;
    }

    private static void fork(List<Channel> out, double[] parent, int i, int n, double parentLength,
                             SplittableRandom rng, int passes, double jaggedness, int depth, double maxForkLength) {
        double px = parent[i * 3], py = parent[i * 3 + 1], pz = parent[i * 3 + 2];
        int j = Math.min(n - 1, i + 1);
        double dx = parent[j * 3] - px, dy = parent[j * 3 + 1] - py, dz = parent[j * 3 + 2] - pz;
        double dl = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dl < 1e-9) return;
        dx /= dl; dy /= dl; dz /= dl;
        Basis f = Basis.around(dx, dy, dz);
        double ang = rng.nextDouble() * Math.PI * 2;
        double spread = 0.5 + rng.nextDouble() * 0.6; // ~30-60 degrees off the channel
        double remaining = parentLength * (1.0 - i / (double) (n - 1));
        double forkLen = Math.min(maxForkLength, Math.max(0.3, remaining * (0.25 + rng.nextDouble() * 0.3)));
        double ox = dx + spread * (Math.cos(ang) * f.ux + Math.sin(ang) * f.vx);
        double oy = dy + spread * (Math.cos(ang) * f.uy + Math.sin(ang) * f.vy);
        double oz = dz + spread * (Math.cos(ang) * f.uz + Math.sin(ang) * f.vz);
        double ol = Math.sqrt(ox * ox + oy * oy + oz * oz);
        double ex = px + ox / ol * forkLen, ey = py + oy / ol * forkLen, ez = pz + oz / ol * forkLen;
        double[] pts = jagged(px, py, pz, ex, ey, ez, Math.max(1, passes - 1 - depth), jaggedness, rng);
        int m = pts.length / 3;
        out.add(new Channel(pts, m, depth == 1 ? 0.5f : 0.28f, depth));
        if (depth < 2) {
            for (int k = 1; k < m - 1; k++) {
                if (rng.nextDouble() < 0.18) fork(out, pts, k, m, forkLen, rng, passes, jaggedness, depth + 1, maxForkLength);
            }
        }
    }

    /** A jagged polyline from a to b with {@code 2^passes + 1} points; the ends are exact. */
    public static double[] jagged(double ax, double ay, double az, double bx, double by, double bz,
                                  int passes, double jaggedness, SplittableRandom rng) {
        return jagged(ax, ay, az, bx, by, bz, passes, jaggedness, rng, Double.POSITIVE_INFINITY);
    }

    /** As above with the sideways push capped per pass (halving each pass, never below 0.15 block) so the whole
     *  path strays about {@code maxOffset} at most. */
    public static double[] jagged(double ax, double ay, double az, double bx, double by, double bz,
                                  int passes, double jaggedness, SplittableRandom rng, double maxOffset) {
        int n = 2;
        double[] pts = {ax, ay, az, bx, by, bz};
        double cx = bx - ax, cy = by - ay, cz = bz - az;
        Basis f = Basis.around(cx, cy, cz);
        for (int pass = 0; pass < passes; pass++) {
            double[] next = new double[(n * 2 - 1) * 3];
            for (int i = 0; i < n - 1; i++) {
                double x0 = pts[i * 3], y0 = pts[i * 3 + 1], z0 = pts[i * 3 + 2];
                double x1 = pts[i * 3 + 3], y1 = pts[i * 3 + 4], z1 = pts[i * 3 + 5];
                double seg = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));
                double off = Math.min(seg * jaggedness, Math.max(0.15, maxOffset * 0.5 / (1 << pass)));
                double a = (rng.nextDouble() * 2 - 1) * off, b = (rng.nextDouble() * 2 - 1) * off;
                next[i * 6] = x0; next[i * 6 + 1] = y0; next[i * 6 + 2] = z0;
                next[i * 6 + 3] = (x0 + x1) * 0.5 + a * f.ux + b * f.vx;
                next[i * 6 + 4] = (y0 + y1) * 0.5 + a * f.uy + b * f.vy;
                next[i * 6 + 5] = (z0 + z1) * 0.5 + a * f.uz + b * f.vz;
            }
            int last = (n - 1) * 3;
            next[next.length - 3] = pts[last];
            next[next.length - 2] = pts[last + 1];
            next[next.length - 1] = pts[last + 2];
            pts = next;
            n = n * 2 - 1;
        }
        return pts;
    }
}
