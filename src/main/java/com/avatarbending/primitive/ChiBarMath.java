package com.avatarbending.primitive;

/**
 * The numbers behind the client chi bar: how full it is, the label, and the easing that makes the
 * once-per-half-second chi sync look smooth. Pure; the overlay only draws what this returns. The
 * displayed value is cosmetic: the server's chi (synced) is the truth.
 */
public final class ChiBarMath {
    /** Fraction of the gap closed per client tick (20 Hz): the bar settles in about a third of a second. */
    public static final float EASE = 0.35f;

    private ChiBarMath() {}

    /** chi / max clamped to [0, 1]; 0 for a non-positive or non-finite max or a non-finite chi. */
    public static float fraction(float chi, float max) {
        if (!Float.isFinite(chi) || !Float.isFinite(max) || max <= 0f) return 0f;
        return Math.max(0f, Math.min(1f, chi / max));
    }

    /** One client tick of easing from {@code displayed} toward {@code target}; snaps once within 0.05. */
    public static float approach(float displayed, float target) {
        if (!Float.isFinite(displayed)) return target;
        float gap = target - displayed;
        if (Math.abs(gap) < 0.05f) return target;
        return displayed + gap * EASE;
    }

    /** The number shown next to the bar: whole chi, rounded down (so "have" never reads above the real pool). */
    public static String label(float chi) {
        return Integer.toString((int) Math.floor(Math.max(0f, Float.isFinite(chi) ? chi : 0f) + 1e-3f));
    }
}
