package com.avatarbending.primitive.vfx;

/**
 * Impulse-based camera shake ("trauma" model). Each impulse adds trauma (capped at 1); trauma
 * decays linearly every client tick; the visible shake is {@code trauma^2}, so small bumps are
 * subtle and big impacts are sharp but brief. The camera angles come from smooth noise, never a
 * random jump per frame. Pure: the client feeds it impulses and ticks and reads the angles.
 */
public final class CameraShake {

    /** Trauma lost per client tick: a full-strength impact settles in under a second. */
    public static final float DECAY_PER_TICK = 0.065f;
    public static final float MAX_YAW_DEGREES = 2.4f;
    public static final float MAX_PITCH_DEGREES = 2.0f;
    public static final float MAX_ROLL_DEGREES = 1.6f;
    /** Noise lattice steps per second: fast enough to read as a jolt, slow enough not to strobe. */
    public static final double FREQUENCY = 14.0;

    private float trauma;
    private final long seed;

    public CameraShake(long seed) {
        this.seed = seed;
    }

    /** Adds an impulse of {@code amount} (0..1 typical); NaN and negatives are ignored. */
    public void add(float amount) {
        if (!(amount > 0f)) return;
        trauma = Math.min(1f, trauma + amount);
    }

    public void tick() {
        trauma = Math.max(0f, trauma - DECAY_PER_TICK);
    }

    public void clear() {
        trauma = 0f;
    }

    public float trauma() { return trauma; }

    /** The visible shake strength, {@code trauma^2}. */
    public float intensity() { return trauma * trauma; }

    public boolean active() { return trauma > 0f; }

    /** Yaw offset in degrees at time {@code seconds}. */
    public float yaw(double seconds) {
        return (float) (MAX_YAW_DEGREES * intensity() * Flicker.noise(seconds * FREQUENCY, seed));
    }

    public float pitch(double seconds) {
        return (float) (MAX_PITCH_DEGREES * intensity() * Flicker.noise(seconds * FREQUENCY + 100.0, seed + 1));
    }

    public float roll(double seconds) {
        return (float) (MAX_ROLL_DEGREES * intensity() * Flicker.noise(seconds * FREQUENCY + 200.0, seed + 2));
    }

    /**
     * How much of an impulse of {@code strength} reaches a viewer {@code distance} blocks away when
     * it is felt out to {@code radius}: quadratic falloff, nothing at or beyond the radius.
     */
    public static float attenuate(float strength, double distance, double radius) {
        if (!(strength > 0f) || !(radius > 0.0) || !(distance >= 0.0)) return 0f;
        if (distance >= radius) return 0f;
        double f = 1.0 - distance / radius;
        return (float) (strength * f * f);
    }
}
