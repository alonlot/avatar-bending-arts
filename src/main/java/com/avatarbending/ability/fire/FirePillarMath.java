package com.avatarbending.ability.fire;

/**
 * Pure geometry and timing of the fire pillar (the {@code fire_stream} SHIFT variant): a vertical column of
 * flame that erupts from the ground at the aimed point, stands, and sinks. No Minecraft types, so it is
 * JUnit-tested without a game.
 *
 * <p>Timeline of one pillar, in ticks since it appeared: it rises over {@link #RISE_TICKS}, stands at full
 * height until {@link #RISE_TICKS} + {@link #STAND_TICKS}, then sinks over {@link #SINK_TICKS}
 * ({@link #LIFE_TICKS} in all). Creatures inside the column are hurt and lifted once per
 * {@link #PULSE_TICKS}.
 */
public final class FirePillarMath {
    private FirePillarMath() {}

    /** Farthest the pillar can be called from the caster, blocks. */
    public static final double RANGE = 14.0;
    /** Full height of the column, blocks (the show's pillars stand 4 to 6 bodies tall). */
    public static final double HEIGHT = 8.0;
    /** Radius of the column, blocks. */
    public static final double RADIUS = 1.3;
    public static final int RISE_TICKS = 4;
    /** 1.8 s at full height. */
    public static final int STAND_TICKS = 36;
    public static final int SINK_TICKS = 8;
    public static final int LIFE_TICKS = RISE_TICKS + STAND_TICKS + SINK_TICKS;
    /** Ticks between two hurt-and-lift pulses of the same column. */
    public static final int PULSE_TICKS = 12;
    public static final float DAMAGE = 3.0f;
    /** Fire damage of a satellite column (smaller than the main one). */
    public static final float SATELLITE_DAMAGE = 2.0f;
    /** Upward velocity added by one pulse, blocks per tick. */
    public static final double LIFT = 0.75;
    /** Outward velocity added by one pulse, blocks per tick. */
    public static final double PUSH = 0.25;
    public static final int IGNITE_SECONDS = 3;
    /** Number of columns per cast: the aimed one and two that follow it at the sides. */
    public static final int COLUMNS = 3;
    /** Ticks between one column appearing and the next. */
    public static final int STAGGER_TICKS = 6;
    /** Ticks a column's precursor (ground glow, sparks, rumble) shows before it erupts. */
    public static final int PRECURSOR_TICKS = 4;
    /** Distance of a satellite column from the aimed one, blocks. */
    public static final double SATELLITE_DISTANCE = 3.2;
    /** Height of a satellite column relative to the aimed one. */
    public static final double SATELLITE_HEIGHT_FACTOR = 0.8;

    /**
     * Height of the column {@code age} ticks after it appeared, for a column of full height
     * {@code full}: a fast ease-out rise, full height while it stands, an ease-in sink; 0 outside its life.
     */
    public static double heightAt(int age, double full) {
        if (age < 0 || age >= LIFE_TICKS) return 0.0;
        if (age < RISE_TICKS) {
            double u = (age + 1) / (double) RISE_TICKS;
            return full * (1.0 - (1.0 - u) * (1.0 - u));
        }
        if (age < RISE_TICKS + STAND_TICKS) return full;
        double u = (age - RISE_TICKS - STAND_TICKS + 1) / (double) SINK_TICKS;
        return full * Math.max(0.0, 1.0 - u * u);
    }

    /** Whether a hurt-and-lift pulse is due at this age: the first tick of the stand, then every {@link #PULSE_TICKS}. */
    public static boolean pulseDue(int age) {
        if (age < 1 || age >= RISE_TICKS + STAND_TICKS) return false;
        return (age - 1) % PULSE_TICKS == 0;
    }

    /**
     * Whether a creature's box is inside the column: its footprint reaches within {@code radius} of the axis
     * horizontally and it overlaps the height from the ground {@code baseY} up to {@code baseY + height}.
     */
    public static boolean inColumn(double cx, double baseY, double cz, double radius, double height,
                                   double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        if (maxY < baseY || minY > baseY + height) return false;
        return BlazingRingMath.nearestHorizontalSq(cx, cz, minX, minZ, maxX, maxZ) <= radius * radius;
    }

    /**
     * The velocity added by one pulse: {@code lift} up and {@code push} away from the axis, both scaled by
     * {@code 1 - resistance}. A creature exactly on the axis is only lifted.
     */
    public static double[] pulse(double dx, double dz, double lift, double push, double resistance) {
        return BlazingRingMath.knockback(dx, dz, push, lift, resistance);
    }

    /**
     * Offset {x, z} of satellite column {@code index} (1 or 2) from the aimed column, for a caster looking along
     * ({@code lookX}, {@code lookZ}): left and right of the line of sight, a little behind the aimed one so the
     * three do not hide each other. Always {@link #SATELLITE_DISTANCE} long.
     */
    public static double[] satelliteOffset(int index, double lookX, double lookZ) {
        double len = Math.sqrt(lookX * lookX + lookZ * lookZ);
        double fx = len > 1e-6 ? lookX / len : 0.0;
        double fz = len > 1e-6 ? lookZ / len : 1.0;
        double side = index == 1 ? 1.0 : -1.0;
        double ang = Math.toRadians(100.0) * side; // 100 degrees off the line of sight
        double c = Math.cos(ang), s = Math.sin(ang);
        return new double[] {(fx * c - fz * s) * SATELLITE_DISTANCE, (fx * s + fz * c) * SATELLITE_DISTANCE};
    }
}
