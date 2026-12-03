package com.avatarbending.core.earth;

/**
 * Pure rules of Dust Cloud (earth spec #10): the size and life of a raised cloud, who it blinds,
 * the reach of the summoned storm, and the cadence of dust-stepping. The Minecraft side
 * ({@code entity.earth.DustCloudConstruct}, {@code world.earth.SummonTheStormBehaviour},
 * {@code world.earth.DustSteppingBehaviour}) applies these decisions.
 */
public final class DustCloudRules {
    /** Cloud radius at release 1.0 (blocks), and its cap. */
    public static final double CLOUD_RADIUS = 3.5;
    public static final double MAX_CLOUD_RADIUS = 8.0;
    /** The cloud stands this tall over the ground it was raised from. */
    public static final double CLOUD_HEIGHT = 3.5;
    /** Cloud life at release 1.0, and its cap (ticks). */
    public static final int CLOUD_LIFE = 160;
    public static final int MAX_CLOUD_LIFE = 400;
    /** Ticks the cloud takes to billow out to its full radius (the stamps of the shimmy). */
    public static final int CLOUD_GROW_TICKS = 24;
    /** Blindness re-applied this often to everyone the cloud blinds (ticks), lasting {@link #BLIND_TICKS}. */
    public static final int BLIND_INTERVAL = 10;
    public static final int BLIND_TICKS = 40;

    /** Storm: everything within this distance of the bender is abraded every {@link #STORM_INTERVAL} ticks. */
    public static final double STORM_RADIUS = 2.5;
    public static final int STORM_INTERVAL = 10;
    /** On sand the storm is a sandbender's: it reaches this far (the show's Si Wong storms are 5 to 6 blocks round). */
    public static final double SAND_STORM_RADIUS = 5.5;

    /** The storm's radius over {@code sand} (big) or any other earth (the small ring round the bender). */
    public static double stormRadius(boolean sand) {
        return sand ? SAND_STORM_RADIUS : STORM_RADIUS;
    }
    public static final float STORM_DAMAGE = 1.5f;
    public static final int STORM_BLIND_TICKS = 20;

    /** Dust-stepping: a pillar rises under the next foot after this much walking (blocks) ... */
    public static final double STRIDE = 0.8;
    /** ... and at most this often (ticks): an unhurried cadence. */
    public static final int MIN_STRIDE_TICKS = 7;
    /** The cast climbs this many strides up into the air, one every {@link #CLIMB_STRIDE_TICKS}. */
    public static final int CLIMB_STRIDES = 4;
    public static final int CLIMB_STRIDE_TICKS = 10;
    public static final int CLIMB_TICKS = CLIMB_STRIDES * CLIMB_STRIDE_TICKS;
    /** Each climbing stride rises this much and moves this far along the look (blocks). */
    public static final double CLIMB_RISE = 0.6;
    public static final double CLIMB_RUN = 0.8;

    private DustCloudRules() {}

    /** The cloud's full radius for a cast's release multiplier. */
    public static double cloudRadius(float release) {
        return Math.min(MAX_CLOUD_RADIUS, CLOUD_RADIUS * EarthRules.clampRelease(release));
    }

    /** The radius {@code ticks} after the cloud was raised: it billows out with the stamps. */
    public static double grownRadius(double full, int ticks) {
        double t = Math.max(0, Math.min(CLOUD_GROW_TICKS + 4, ticks + 4)) / (double) (CLOUD_GROW_TICKS + 4);
        return full * Math.max(0.25, t);
    }

    /**
     * True if a point offset ({@code dx}, {@code dy}, {@code dz}) from the cloud's foot centre is
     * inside the cloud: a cylinder of {@code radius} standing {@link #CLOUD_HEIGHT} tall (a little
     * below the foot too, for uneven ground).
     */
    public static boolean inside(double dx, double dy, double dz, double radius) {
        if (!Double.isFinite(dx) || !Double.isFinite(dy) || !Double.isFinite(dz)) return false;
        return dy >= -1.0 && dy <= CLOUD_HEIGHT && dx * dx + dz * dz <= radius * radius;
    }

    /**
     * Who a dust cloud blinds (ruling, from the spec's "blinds non-seismic viewers"): everyone in it
     * except the bender who raised it, anyone feeling the world through seismic sense, and anyone
     * whose Si Wong sandbender goggles keep the sand out (earth spec 5).
     */
    public static boolean blinds(boolean isMaker, boolean seismicSense, boolean goggles) {
        return !isMaker && !seismicSense && !goggles;
    }

    /** Storm abrasion per pulse for a release multiplier. */
    public static float stormDamage(float magnitude) {
        return STORM_DAMAGE * Math.max(1f, EarthRules.clampRelease(magnitude));
    }

    /**
     * Dust-stepping: true when the next foot lands on a fresh pillar - the bender has walked a
     * stride on air and the last pillar is at least {@link #MIN_STRIDE_TICKS} old.
     */
    public static boolean strideDue(double walked, int ticksSinceLast) {
        return walked >= STRIDE && ticksSinceLast >= MIN_STRIDE_TICKS;
    }

    /** The climbing stride the cast is on {@code tick} ticks after it (0-based), or -1 once climbed. */
    public static int climbStride(int tick) {
        if (tick < 0 || tick >= CLIMB_TICKS) return -1;
        return tick / CLIMB_STRIDE_TICKS;
    }

    /** The side of the foot that lands on stride {@code n}: +1 left, -1 right, alternating. */
    public static int footSide(int n) {
        return (n & 1) == 0 ? 1 : -1;
    }
}
