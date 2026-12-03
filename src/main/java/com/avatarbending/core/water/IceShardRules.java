package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The layout of the rendered ice shards that stand over the real ice blocks of the iceberg spire (#7) and the
 * creeping ice / ice line / lock (#8): which crystals, where, how long, how fat, which way they lean. Pure (no
 * Minecraft types, JUnit-tested): the server only sends the kind, a size parameter, a heading and the entity id as the
 * seed, and the client builds the same shards from them.
 * <p>Offsets are relative to the construct's position (world axes); a direction is a unit vector the shard's tip
 * points along; {@code radius} is the half-width of its base.
 */
public final class IceShardRules {
    private IceShardRules() {}

    public enum Kind { SPIRE, ROW, RING, COLUMN }

    public record Shard(double ox, double oy, double oz, double dx, double dy, double dz, double length, double radius) {
        public double tipY() { return oy + dy * length; }
    }

    /** The spire's main cone stands this far above the top block, so the point clears the stack. */
    public static final double SPIRE_TIP_OVER = 1.3;
    /** Half-width of the spire cone at its foot: it covers the 3x3 base (half-width 1.5 at the faces). */
    public static final double SPIRE_BASE_RADIUS = 1.4;
    public static final double ROW_MIN_LENGTH = 0.45, ROW_MAX_LENGTH = 0.95;
    public static final double RING_MIN_LENGTH = 1.2, RING_MAX_LENGTH = 1.8;
    public static final int RING_MIN_COUNT = 6, RING_MAX_COUNT = 8;
    public static final double COLUMN_TIP_OVER = 0.9;

    /**
     * @param param SPIRE and COLUMN: the height of the block stack in blocks; RING: the ring radius; ROW: unused
     * @param heading direction of travel, radians ({@code (cos, sin)} on the X / Z plane); ROW only
     */
    public static List<Shard> shards(Kind kind, double param, double heading, long seed) {
        Random rnd = new Random(seed * 0x9E3779B97F4A7C15L + kind.ordinal());
        double p = Double.isFinite(param) ? Math.max(0, param) : 0;
        double h = Double.isFinite(heading) ? heading : 0;
        List<Shard> out = new ArrayList<>();
        switch (kind) {
            case SPIRE -> {
                out.add(new Shard(0, 0, 0, 0, 1, 0, p + SPIRE_TIP_OVER, SPIRE_BASE_RADIUS));
                int n = 7;
                for (int i = 0; i < n; i++) {
                    double a = (i + 0.4 * rnd.nextDouble()) * (Math.PI * 2 / n);
                    double ring = 1.55 + 0.45 * rnd.nextDouble();
                    double lean = Math.toRadians(20 + 18 * rnd.nextDouble());
                    double len = Math.min(0.55 * p + 0.6, 1.5 + 1.4 * rnd.nextDouble());
                    out.add(lean(Math.cos(a) * ring, 0, Math.sin(a) * ring, a, lean, len, 0.28 + 0.1 * rnd.nextDouble()));
                }
                for (int i = 0; i < 4; i++) {
                    double a = (i + 0.5 + 0.3 * rnd.nextDouble()) * (Math.PI / 2);
                    out.add(lean(Math.cos(a) * 2.3, 0, Math.sin(a) * 2.3, a, Math.toRadians(35 + 15 * rnd.nextDouble()),
                            0.8 + 0.5 * rnd.nextDouble(), 0.2));
                }
            }
            case ROW -> {
                double fx = Math.cos(h), fz = Math.sin(h), sx = -fz, sz = fx;
                for (int i = 0; i < 3; i++) {
                    double lat = (i - 1) * 0.5 + 0.12 * (rnd.nextDouble() - 0.5);
                    double fwd = 0.25 * (rnd.nextDouble() - 0.5);
                    double len = (i == 1 ? ROW_MAX_LENGTH - 0.1 : ROW_MIN_LENGTH) + 0.15 * rnd.nextDouble();
                    out.add(lean(sx * lat + fx * fwd, 0, sz * lat + fz * fwd, h, Math.toRadians(35 + 15 * rnd.nextDouble()),
                            Math.min(ROW_MAX_LENGTH, len), 0.13 + 0.04 * rnd.nextDouble()));
                }
            }
            case RING -> {
                int n = RING_MIN_COUNT + rnd.nextInt(RING_MAX_COUNT - RING_MIN_COUNT + 1);
                double r = Math.max(0.5, p);
                for (int i = 0; i < n; i++) {
                    double a = (i + 0.3 * rnd.nextDouble()) * (Math.PI * 2 / n);
                    double len = RING_MIN_LENGTH + (RING_MAX_LENGTH - RING_MIN_LENGTH) * rnd.nextDouble();
                    // leaning IN: the tip points toward the centre
                    out.add(lean(Math.cos(a) * r, 0, Math.sin(a) * r, a + Math.PI, Math.toRadians(14 + 8 * rnd.nextDouble()),
                            len, 0.27 + 0.05 * rnd.nextDouble()));
                }
            }
            case COLUMN -> {
                out.add(new Shard(0, 0, 0, 0, 1, 0, p + COLUMN_TIP_OVER, 0.55));
                for (int i = 0; i < 2; i++) {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    out.add(lean(Math.cos(a) * 0.55, 0, Math.sin(a) * 0.55, a, Math.toRadians(30), 0.7 + 0.3 * rnd.nextDouble(), 0.13));
                }
            }
        }
        return out;
    }

    /** A shard at (ox, oy, oz) leaning {@code lean} radians off vertical toward the horizontal angle {@code toward}. */
    private static Shard lean(double ox, double oy, double oz, double toward, double lean, double length, double radius) {
        double s = Math.sin(lean);
        return new Shard(ox, oy, oz, Math.cos(toward) * s, Math.cos(lean), Math.sin(toward) * s, length, radius);
    }

    /** The rendered shard stands (and grows in, over a few ticks) to this fraction of its length at age {@code ticks}. */
    public static double grow(double ageTicks, int growTicks) {
        if (!Double.isFinite(ageTicks) || ageTicks <= 0) return 0;
        double t = Math.min(1, ageTicks / Math.max(1, growTicks));
        return 1 - (1 - t) * (1 - t); // fast out, easing in
    }

    /** Fade-out factor over the last {@code fadeTicks} of a {@code total}-tick life (1 = full size). */
    public static double fade(double ageTicks, int total, int fadeTicks) {
        double left = total - ageTicks;
        if (!Double.isFinite(left)) return 1;
        return Math.max(0, Math.min(1, left / Math.max(1, fadeTicks)));
    }
}
