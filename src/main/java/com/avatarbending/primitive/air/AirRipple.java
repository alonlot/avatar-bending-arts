package com.avatarbending.primitive.air;

/**
 * The shape of the Hypersensitivity air-ripple cue (Air spec line 98), as pure numbers. A cue is a
 * few soft arcs around the crosshair, centred on the threat's direction, that swell outward and
 * fade like rings on water, one after another. The client HUD only draws what this returns.
 *
 * <p>Screen convention: angle 0 = straight up (ahead), positive = clockwise (to the right), matching
 * the relative yaw of {@code core.air.Hypersensitivity}. Sizes are GUI pixels. Time is client ticks
 * (20 Hz) plus the partial tick, never frames. Numbers are CONSTANT.
 */
public final class AirRipple {
    /** Number of ripple fronts per cue. */
    public static final int WAVES = 3;
    /** Ticks between one front and the next. */
    public static final int WAVE_DELAY_TICKS = 3;
    /** Ticks one front takes to swell out and fade. */
    public static final int WAVE_DURATION_TICKS = 12;
    /** A cue is gone once its last front has faded. */
    public static final int LIFETIME_TICKS = (WAVES - 1) * WAVE_DELAY_TICKS + WAVE_DURATION_TICKS;

    public static final float START_RADIUS = 24f;
    public static final float END_RADIUS = 64f;

    public static final float MOB_HALF_WIDTH_DEGREES = 28f;
    public static final float MOB_HALF_WIDTH_GROWTH = 12f;
    public static final float PROJECTILE_HALF_WIDTH_DEGREES = 14f;
    public static final float PROJECTILE_HALF_WIDTH_GROWTH = 6f;

    /** Fraction of a front's half-thickness drawn at full brightness before it feathers out. */
    public static final float CORE_FRACTION = 0.35f;

    /** Faintest a cue ever draws at its peak (a barely sensed threat is still readable). */
    public static final float MIN_PEAK_ALPHA = 0.55f;
    private static final float FADE_IN = 0.12f;

    private AirRipple() {}

    /**
     * How far front {@code wave} has travelled, 0..1, at {@code ageTicks} since the cue arrived;
     * negative before it starts and above 1 after it is done (both: do not draw).
     */
    public static float progress(int wave, float ageTicks) {
        return (ageTicks - wave * WAVE_DELAY_TICKS) / WAVE_DURATION_TICKS;
    }

    public static boolean visible(float progress) {
        return progress >= 0f && progress <= 1f;
    }

    /** Ease-out: the ring leaves fast and settles, like a pressure front losing energy. */
    public static float radius(float progress) {
        float p = clamp01(progress);
        float eased = 1f - (1f - p) * (1f - p) * (1f - p);
        return START_RADIUS + (END_RADIUS - START_RADIUS) * eased;
    }

    /**
     * Opacity 0..1 of one front: a quick fade-in, then a long fade-out; stronger senses draw
     * brighter, and each later front is fainter than the one before.
     */
    public static float alpha(float progress, float intensity, int wave) {
        if (!visible(progress)) return 0f;
        float i = Float.isFinite(intensity) ? clamp01(intensity) : 0f;
        float peak = MIN_PEAK_ALPHA + (1f - MIN_PEAK_ALPHA) * i;
        float fadeIn = Math.min(1f, progress / FADE_IN);
        float fadeOut = (float) Math.pow(1f - progress, 1.1);
        float echo = 1f - 0.22f * Math.max(0, wave);
        return clamp01(peak * fadeIn * fadeOut * echo);
    }

    /** Half the angular width of a front: a mob reads as a broad push, a projectile as a sharp one. */
    public static float halfWidthDegrees(float progress, boolean projectile) {
        float p = clamp01(progress);
        return projectile
                ? PROJECTILE_HALF_WIDTH_DEGREES + PROJECTILE_HALF_WIDTH_GROWTH * p
                : MOB_HALF_WIDTH_DEGREES + MOB_HALF_WIDTH_GROWTH * p;
    }

    /** Radial thickness of a front in GUI pixels; thins as it spreads. */
    public static float thickness(float progress, boolean projectile) {
        float base = projectile ? 3.2f : 4.5f;
        return base * (1f - 0.4f * clamp01(progress));
    }

    /** Along-the-arc fade: full at the centre (the threat's direction), zero at the tips. */
    public static float edgeFalloff(float offsetDegrees, float halfWidthDegrees) {
        if (!(halfWidthDegrees > 0f)) return 0f;
        float t = Math.abs(offsetDegrees) / halfWidthDegrees;
        if (t >= 1f) return 0f;
        float s = 1f - t * t;
        return s * s;
    }

    /** Screen x offset from the crosshair of a point at {@code angleDegrees}, {@code radius} out. */
    public static float screenX(float angleDegrees, float radius) {
        return (float) Math.sin(Math.toRadians(angleDegrees)) * radius;
    }

    /** Screen y offset (y grows downward): angle 0 is above the crosshair. */
    public static float screenY(float angleDegrees, float radius) {
        return (float) -Math.cos(Math.toRadians(angleDegrees)) * radius;
    }

    private static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }
}
