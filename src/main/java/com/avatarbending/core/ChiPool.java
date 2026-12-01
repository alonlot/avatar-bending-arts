package com.avatarbending.core;

/** The bending resource. Pure logic: no Minecraft types, so it is unit testable. */
public class ChiPool {
    private float max;
    private float current;

    public ChiPool(float max) {
        this.max = max;
        this.current = max;
    }

    public float get() { return current; }
    public float getMax() { return max; }

    public void setMax(float newMax) {
        this.max = Math.max(1f, newMax);
        if (current > this.max) current = this.max;
    }

    public boolean canSpend(float cost) { return current >= cost; }

    /** Deducts {@code cost} and returns true, or changes nothing and returns false. */
    public boolean spend(float cost) {
        if (!canSpend(cost)) return false;
        current -= cost;
        lastSpent = cost;
        return true;
    }

    private float lastSpent;

    /**
     * What the most recent successful {@link #spend} took, so a cast that is dropped after paying
     * (a queued strike whose bender died) can give back exactly what it cost. Not saved or synced.
     */
    public float lastSpent() { return lastSpent; }

    public void refund(float amount) {
        current = Math.min(max, current + Math.max(0f, amount));
    }

    /**
     * @param regenPerTick base regeneration
     * @param multiplier   element conditions, supplied by the caller
     *                     (0 during a solar eclipse for fire, 2 at full moon for water)
     */
    public void tick(float regenPerTick, float multiplier) {
        if (multiplier <= 0f) return;
        refund(regenPerTick * multiplier);
    }

    /** Used by network sync to apply an authoritative value. */
    public void setFraction(float fraction) {
        current = Math.max(0f, Math.min(max, max * fraction));
    }

    public void setAbsolute(float value) {
        current = Math.max(0f, Math.min(max, value));
    }
}
