package com.avatarbending.core.earth;

/**
 * Pure heartbeat-and-breathing read (earth spec #12 R, canon lie detection / "truth-seeing").
 * A stressed heart - freshly hurt or sprinting - is what the bender reads as a possible lie; the
 * flag is honest about being a stress read.
 */
public final class HeartRead {
    public static final int RESTING_BPM = 64;
    public static final int MAX_BPM = 190;
    public static final int FAST_BREATHING_BPM = 100;

    public record Reading(int bpm, boolean breathingFast, boolean lying) {}

    private HeartRead() {}

    public static Reading of(boolean recentlyHurt, boolean sprinting, float healthFraction) {
        float h = Float.isFinite(healthFraction) ? Math.max(0f, Math.min(1f, healthFraction)) : 1f;
        int bpm = RESTING_BPM + (recentlyHurt ? 38 : 0) + (sprinting ? 30 : 0) + Math.round((1f - h) * 24f);
        bpm = Math.min(bpm, MAX_BPM);
        return new Reading(bpm, bpm >= FAST_BREATHING_BPM, recentlyHurt || sprinting);
    }
}
