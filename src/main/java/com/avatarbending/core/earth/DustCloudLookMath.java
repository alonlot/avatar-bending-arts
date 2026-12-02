package com.avatarbending.core.earth;

/**
 * Pure numbers behind how Dust Cloud and the summoned storm are DRAWN (the gameplay lives in
 * {@link DustCloudRules}): where the cloud thins out so the bender stays readable, how it fades over
 * its last seconds, which way its puffs drift (away from the bender) and the tangent of the storm's
 * turning band.
 */
public final class DustCloudLookMath {
    /** The visible body of the cloud stands this tall (the gameplay cylinder is taller). */
    public static final double VISUAL_HEIGHT = 2.6;
    /** The cloud thins out over its last this many ticks. */
    public static final int THIN_OUT_TICKS = 60;
    /** Near the bender only this fraction of the cloud's dust is drawn (a thin haze). */
    public static final double HAZE = 0.1;
    /** Within this far of the bender there is only haze; the full cloud is drawn from {@link #CASTER_FULL}. */
    public static final double CASTER_CLEAR = 2.3;
    public static final double CASTER_FULL = 3.6;
    /** Same for a creature inside the cloud (a husk, a target). */
    public static final double OTHER_CLEAR = 1.5;
    public static final double OTHER_FULL = 2.4;

    /** A dust-step pillar is drawn this thin (blocks): a slim stalk that nearly vanishes against the dust. */
    public static final float PILLAR_WIDTH = 0.12f;
    /** The foot-plate on top of a dust-step pillar (blocks across) and its thickness. */
    public static final float PILLAR_CAP = 0.28f;
    public static final float PILLAR_CAP_THICK = 0.08f;

    private DustCloudLookMath() {}

    /**
     * How much of the cloud's dust is drawn {@code dist} blocks from something that must stay readable:
     * {@link #HAZE} up to {@code clear}, 1 from {@code full} on, a smooth rise between.
     */
    public static double density(double dist, double clear, double full) {
        if (!Double.isFinite(dist)) return 1.0;
        if (dist <= clear) return HAZE;
        if (dist >= full) return 1.0;
        double t = (dist - clear) / (full - clear);
        double s = t * t * (3.0 - 2.0 * t);
        return HAZE + (1.0 - HAZE) * s;
    }

    /** Density at a point {@code distCaster} from the bender and {@code distNearestOther} from the nearest creature. */
    public static double density(double distCaster, double distNearestOther) {
        return density(distCaster, CASTER_CLEAR, CASTER_FULL) * density(distNearestOther, OTHER_CLEAR, OTHER_FULL);
    }

    /** 1 while the cloud stands, falling to 0 over the last {@link #THIN_OUT_TICKS} ticks of its {@code life}. */
    public static float fade(int life) {
        if (life <= 0) return 0f;
        float t = Math.min(1f, life / (float) THIN_OUT_TICKS);
        return t * t * (3f - 2f * t);
    }

    /** Unit horizontal direction from {@code (fromX, fromZ)} to {@code (toX, toZ)}; (0, 0) if they coincide. */
    public static double[] outward(double fromX, double fromZ, double toX, double toZ) {
        double dx = toX - fromX, dz = toZ - fromZ;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (!(len > 1.0E-6)) return new double[]{0, 0};
        return new double[]{dx / len, dz / len};
    }

    /** Unit tangent (x, z) of a counter-clockwise circle at angle {@code a}: the way the storm's grit flies. */
    public static double[] tangent(double a) {
        return new double[]{-Math.sin(a), Math.cos(a)};
    }

    /** Speed (blocks per tick) of grit riding a ring of {@code radius} that turns {@code turnPerTick} radians a tick. */
    public static double tangentialSpeed(double radius, double turnPerTick) {
        return Math.abs(radius * turnPerTick);
    }
}
