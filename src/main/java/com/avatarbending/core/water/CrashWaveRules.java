package com.avatarbending.core.water;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * The radial crash wave (round-2 show item 09): the release of the water sphere shield. The sphere's bands drop
 * and a tube ring of water, {@value #HEIGHT_MIN} to {@value #HEIGHT_MAX} blocks tall with a white foam crest, runs
 * outward along the ground from {@value #START_RADIUS} to {@value #END_RADIUS} blocks in {@value #DURATION_TICKS}
 * ticks. It hugs the ground (up or down one block per block of run), breaks on a wall, and shoves each target it
 * passes outward ONCE. Pure: no Minecraft types, JUnit-tested.
 */
public final class CrashWaveRules {
    private CrashWaveRules() {}

    /** Ring radius when the wave leaves the sphere, and the farthest it runs (blocks). */
    public static final double START_RADIUS = 1.5;
    public static final double END_RADIUS = 8.0;
    /** The run takes 1.2 s. */
    public static final int DURATION_TICKS = 24;
    /** Tube ring height, from the floor to the foam crest: it swells and settles inside this band. */
    public static final double HEIGHT_MIN = 1.0;
    public static final double HEIGHT_MAX = 1.2;
    /** Knockback strength straight outward, and the small lift that takes a target off its feet. */
    public static final double KNOCKBACK = 1.2;
    public static final double LIFT = 0.3;
    /** Damage is modest: the wave is crowd control, not a killing blow. */
    public static final float DAMAGE = 3f;
    /** A target is struck while the front is within this many blocks of it (the ring is about a block thick). */
    public static final double REACH = 0.9;
    /** Sectors the ring is split into; each one runs and breaks on its own. */
    public static final int SECTORS = 48;
    /** Step of the march along a sector (blocks). */
    public static final double MARCH = 0.25;
    /** The wave climbs or drops this many blocks per block of run and no more; a bigger rise is a wall. */
    public static final double MAX_STEP = 1.01;
    /** Nobody is hit this far under or over the floor of the ring (blocks, measured on the target's feet). */
    public static final double HIT_BELOW = 0.6;
    public static final double HIT_ABOVE = 2.2;

    /** Ring radius {@code ticks} after the release: eases out from 1.5 to 8 (fast at first, settling at the end). */
    public static double radius(float ticks) {
        double u = clampUnit(ticks / (double) DURATION_TICKS);
        double eased = 1.0 - (1.0 - u) * (1.0 - u);
        return START_RADIUS + (END_RADIUS - START_RADIUS) * eased;
    }

    /** Tube height {@code ticks} after the release: swells from 1.0 to 1.2 mid-run and settles back. */
    public static double height(float ticks) {
        double u = clampUnit(ticks / (double) DURATION_TICKS);
        return HEIGHT_MIN + (HEIGHT_MAX - HEIGHT_MIN) * Math.sin(Math.PI * u);
    }

    /** Fade 0..1 over the last third of the run: the ring thins out and is gone at the end. */
    public static float fade(float ticks) {
        double u = clampUnit(ticks / (double) DURATION_TICKS);
        return (float) clampUnit((u - 0.66) / 0.34);
    }

    /** Horizontal unit direction (dx, dz) outward from the centre; a target on the centre is shoved along +z. */
    public static double[] outward(double dx, double dz) {
        double len = Math.sqrt(dx * dx + dz * dz);
        if (!(len > 1e-6)) return new double[] {0, 1};
        return new double[] {dx / len, dz / len};
    }

    /** Whether the front of a sector that has run to {@code frontRadius} has reached a target {@code dist} out. */
    public static boolean reached(double frontRadius, double dist) {
        return dist <= frontRadius + REACH && dist >= START_RADIUS - REACH;
    }

    /** Whether a target's feet at {@code feetY} are inside the ring's height over a floor at {@code floorY}. */
    public static boolean inHeight(double feetY, double floorY) {
        return Double.isFinite(floorY) && feetY >= floorY - HIT_BELOW && feetY <= floorY + HIT_ABOVE;
    }

    /** Index of the sector the offset ({@code dx}, {@code dz}) from the centre falls in. */
    public static int sectorOf(double dx, double dz) {
        double a = Math.atan2(dz, dx);
        if (a < 0) a += 2 * Math.PI;
        return Math.min(SECTORS - 1, (int) (a / (2 * Math.PI) * SECTORS));
    }

    /** Centre angle (radians) of sector {@code k}. */
    public static double angleOf(int k) { return 2 * Math.PI * (k + 0.5) / SECTORS; }

    /** The floor height under a point of the ring, or NaN when there is none. */
    @FunctionalInterface
    public interface FloorProbe {
        double floorAt(int sector, double radius);
    }

    /**
     * The ring's sectors. Each runs outward over the floor; a rise of more than {@link #MAX_STEP} blocks, or a
     * missing floor ahead (a drop of more than a step), breaks it there: it never runs on past a wall. Deterministic
     * for a given probe, so the server and the client agree where the ring stopped.
     */
    public static final class Front {
        private final double[] radius = new double[SECTORS];
        private final double[] floor = new double[SECTORS];
        private final boolean[] broken = new boolean[SECTORS];
        private double target = START_RADIUS;

        public Front(double startFloor) {
            java.util.Arrays.fill(radius, START_RADIUS);
            java.util.Arrays.fill(floor, startFloor);
        }

        /** Runs every unbroken sector on to {@code toRadius} (never backwards). */
        public void advance(double toRadius, FloorProbe probe) {
            if (!(toRadius > target)) return;
            target = toRadius;
            for (int k = 0; k < SECTORS; k++) {
                if (broken[k]) continue;
                double r = radius[k];
                while (r < toRadius) {
                    double next = Math.min(toRadius, r + MARCH);
                    double f = probe.floorAt(k, next);
                    if (!Double.isFinite(f) || Math.abs(f - floor[k]) > MAX_STEP) {
                        broken[k] = true;
                        break;
                    }
                    floor[k] = f;
                    r = next;
                }
                radius[k] = r;
            }
        }

        /** How far sector {@code k} has run. */
        public double radius(int k) { return radius[k]; }

        /** Floor height under the head of sector {@code k}. */
        public double floor(int k) { return floor[k]; }

        public boolean broken(int k) { return broken[k]; }

        /** The radius every unbroken sector has run to. */
        public double target() { return target; }
    }

    /** Targets the wave has struck: each is hit once, whatever the ring does after. */
    public static final class HitOnce {
        private final Set<UUID> hit = new HashSet<>();

        /** True the first time {@code id} is offered, false after. */
        public boolean first(UUID id) { return hit.add(id); }

        public boolean has(UUID id) { return hit.contains(id); }

        public int count() { return hit.size(); }
    }

    private static double clampUnit(double v) {
        return Double.isFinite(v) ? Math.max(0.0, Math.min(1.0, v)) : 0.0;
    }
}
