package com.avatarbending.ability.fire;

/**
 * Pure geometry and timing of the camp ring, Blazing Ring's FULL HOLD: a stationary ring of fire on the
 * ground round the caster that breathes (swells on an exhale, settles on an inhale). No Minecraft types.
 *
 * <p>A hold shorter than {@link #THRESHOLD} is the ordinary spin kick. From the threshold to a full charge
 * the ring's radius grows from {@link #MIN_RADIUS} to {@link #MAX_RADIUS}.
 */
public final class BlazingRingCampMath {
    private BlazingRingCampMath() {}

    /** Charge (0..1) at and above which a release raises the camp ring instead of kicking (1.2 s of the 1.5 s hold). */
    public static final float THRESHOLD = 0.8f;
    public static final double MIN_RADIUS = 3.5;
    public static final double MAX_RADIUS = 8.0;
    /** Half the width of the flame band that hurts, blocks. */
    public static final double HALF_WIDTH = 1.0;
    /** Half the height of the hurt band above the floor, blocks. */
    public static final double HEIGHT = 2.5;
    /** Ticks of one breath: the exhale swells for {@link #EXHALE_TICKS}, the inhale settles for the rest. */
    public static final int PERIOD_TICKS = 36;
    public static final int EXHALE_TICKS = 16;
    /** Ticks the ring grows in before it is full size. */
    public static final int GROW_TICKS = 10;
    /** 7 s: the cap (the hold itself cannot be kept after the release). */
    public static final int LIFE_TICKS = 140;
    /** Ticks a creature that was hurt by the ring is spared by it. */
    public static final int REHIT_TICKS = 16;
    public static final float DAMAGE = 3.0f;
    public static final double PUSH = 0.6;
    public static final double LIFT = 0.25;
    public static final int IGNITE_SECONDS = 2;
    /** Flame height of the rim at rest and at the top of a breath, blocks. */
    public static final double REST_HEIGHT = 1.8;
    public static final double SWELL_HEIGHT = 2.7;

    /** Whether a hold of {@code charge} raises the camp ring. */
    public static boolean isCampHold(float charge) {
        return !Float.isNaN(charge) && charge >= THRESHOLD;
    }

    /** Radius of the ring for a hold of {@code charge} (3.5 at the threshold, 8 at a full charge; clamped). */
    public static double radiusFor(float charge) {
        if (Float.isNaN(charge)) return MIN_RADIUS;
        double u = (Math.min(1.0f, charge) - THRESHOLD) / (1.0 - THRESHOLD);
        u = Math.max(0.0, Math.min(1.0, u));
        return MIN_RADIUS + (MAX_RADIUS - MIN_RADIUS) * u;
    }

    /**
     * Breath level 0..1 {@code age} ticks into the ring's life: a smooth swell over the exhale, a slower
     * settle over the inhale, repeating every {@link #PERIOD_TICKS}.
     */
    public static double breath(int age) {
        if (age < 0) return 0.0;
        int ph = age % PERIOD_TICKS;
        if (ph < EXHALE_TICKS) {
            double u = ph / (double) EXHALE_TICKS;
            return Math.sin(u * Math.PI / 2.0);
        }
        double u = (ph - EXHALE_TICKS) / (double) (PERIOD_TICKS - EXHALE_TICKS);
        return 0.5 + 0.5 * Math.cos(u * Math.PI);
    }

    /** Whether {@code age} is the first tick of an exhale (the mouth flame, the sound). */
    public static boolean exhaleStart(int age) {
        return age >= 0 && age % PERIOD_TICKS == 0;
    }

    /** The ring's radius at {@code age} ticks: grows in over {@link #GROW_TICKS} then swells 5 % on each breath. */
    public static double radiusAt(double base, int age) {
        double grow = age >= GROW_TICKS ? 1.0 : Math.max(0.0, age / (double) GROW_TICKS);
        double eased = 1.0 - (1.0 - grow) * (1.0 - grow);
        return base * eased * (1.0 + 0.05 * breath(age));
    }

    /** Flame height of the rim at {@code age}. */
    public static double flameHeight(int age) {
        return REST_HEIGHT + (SWELL_HEIGHT - REST_HEIGHT) * breath(age);
    }

    /**
     * Whether a creature box touches the ring's band: the circle of {@code radius} widened by
     * {@link #HALF_WIDTH} each way, up to {@link #HEIGHT} over the floor {@code baseY}. A box well inside or
     * well outside the band does not.
     */
    public static boolean touchesBand(double cx, double baseY, double cz, double radius,
                                      double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        return BlazingRingMath.touchesRing(cx, baseY + HEIGHT / 2.0, cz, radius, HALF_WIDTH, HEIGHT / 2.0,
                minX, minY, minZ, maxX, maxY, maxZ);
    }
}
