package com.avatarbending.primitive;

/**
 * Scale and turbulence-strength over a flame particle's life. Pure logic, mirrored in
 * build_scripts/preview_fire_fists_vfx.py.
 */
public final class FlameCurve {
    private FlameCurve() {}

    /** Grows out of the emitter, peaks, then shrinks - a parabolic hump. */
    public static float scaleAt(float lifeFraction) {
        float t = clamp01(lifeFraction);
        float hump = 4f * t * (1f - t); // 0 at both ends, 1 at t=0.5 - a parabola, not a smoothstep
        return 0.35f + 0.9f * hump;
    }

    /** Turbulence ramps in quickly then holds near-full strength through most of life. */
    public static float turbulenceAt(float lifeFraction) {
        float t = clamp01(lifeFraction);
        return (float) (1.0 - Math.pow(1.0 - Math.min(1f, t / 0.3f), 2));
    }

    private static float clamp01(float v) { return Math.max(0f, Math.min(1f, v)); }
}
