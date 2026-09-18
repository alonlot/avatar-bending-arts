package com.avatarbending.core;

/**
 * Pure temperature rule for the carriable Eternal Flame (Fire spec section 5: "must be held at
 * constant temperature; quest item"; section 2: "too small and it dies, too large and it spirals
 * out of control"). No Minecraft types, so it is unit-testable; {@code EternalFlameItem} is a
 * thin shell that stores the value in the stack's NBT and applies the outcome in the world.
 *
 * <p>Deviation from canon (explicit, per master spec section 4): the show gives no numbers, so
 * the 0.0-1.0 scale, the 0.35-0.85 safe band, the decay and feed amounts are this mod's own
 * tuning (Plan 1E Task 3), not wiki facts. At {@link #DECAY_PER_TICK} a flame fed to
 * {@link #START_TEMP} lasts 2400 ticks (two minutes) unattended.
 */
public final class EternalFlameTemperature {
    public static final float START_TEMP = 0.6f;
    public static final float DECAY_PER_TICK = 0.00025f;
    public static final float FEED_AMOUNT = 0.12f;
    public static final float SAFE_LOW = 0.35f;
    public static final float SAFE_HIGH = 0.85f;
    public static final float RESET_TEMP = 0.6f;

    /** What one carried tick did to the flame. */
    public enum Outcome {
        /** Still alive; keep the new temperature. */
        BURNING,
        /** "Too small and it dies": the flame has gone out and the item is consumed. */
        DIED,
        /** "Too large and it spirals out of control": burns the holder, then settles to reset. */
        SURGED
    }

    /** Tooltip band of a temperature. */
    public enum State { WAVERING, STEADY, ROARING }

    /** Result of {@link #tick}: the temperature to store and what happened. */
    public record Tick(float temperature, Outcome outcome) {}

    private EternalFlameTemperature() {}

    public static float clamp(float value) {
        return Math.max(0f, Math.min(1f, value));
    }

    /** Right-click: feeding the flame raises it by {@link #FEED_AMOUNT}, capped at 1.0. */
    public static float feed(float temperature) {
        return clamp(temperature + FEED_AMOUNT);
    }

    /** One tick in a carrier's inventory: passive decay, then the die / surge bounds. */
    public static Tick tick(float temperature) {
        float next = temperature - DECAY_PER_TICK;
        if (next <= 0f) return new Tick(0f, Outcome.DIED);
        if (next > SAFE_HIGH) return new Tick(RESET_TEMP, Outcome.SURGED);
        return new Tick(clamp(next), Outcome.BURNING);
    }

    public static State state(float temperature) {
        if (temperature < SAFE_LOW) return State.WAVERING;
        if (temperature > SAFE_HIGH) return State.ROARING;
        return State.STEADY;
    }
}
