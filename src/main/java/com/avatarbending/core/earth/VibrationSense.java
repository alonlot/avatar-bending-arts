package com.avatarbending.core.earth;

/**
 * Badgermole senses (earth spec 3, 7; ruling P-7). Badgermoles are blind: they target by the
 * vibration of movement through the ground, never by sight or light. Music calms them.
 */
public final class VibrationSense {
    /** P-7: hostile to players within 6 blocks. */
    public static final double HOSTILE_RANGE = 6.0;
    /** Blocks travelled between two samples that count as a footfall (walking covers ~2). */
    public static final double MOVE_THRESHOLD = 0.3;
    /** Sampling interval; must be even because goal selection runs on even ticks. */
    public static final int SAMPLE_TICKS = 10;
    /** A target that stops making vibration is forgotten after this long. */
    public static final int FORGET_TICKS = 40;
    /** P-7: music pacifies for 5 minutes. */
    public static final long PACIFY_TICKS = 6000L;
    /** P-7: music within 16 blocks. */
    public static final double MUSIC_RADIUS = 16.0;

    private VibrationSense() {}

    /**
     * Whether a body that moved by (dx, dy, dz) since the last sample, at {@code distance} blocks,
     * is felt. Sneaking makes no vibration (the rule vanilla's sculk uses).
     */
    public static boolean perceives(double dx, double dy, double dz, boolean sneaking, double distance) {
        if (sneaking || distance > HOSTILE_RANGE) return false;
        return Math.sqrt(dx * dx + dz * dz) >= MOVE_THRESHOLD || Math.abs(dy) >= MOVE_THRESHOLD;
    }

    /** Whether music played {@code distance} blocks away reaches the badgermole. */
    public static boolean hearsMusic(double distance) {
        return distance <= MUSIC_RADIUS;
    }
}
