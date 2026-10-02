package com.avatarbending.primitive;

/**
 * Per-vertex ribbon colour, precomputed once per (ramp, brightness, segment count) instead of
 * sampled - allocating a float[] - for every vertex of every ribbon every frame (F3 review minor,
 * fixed in Plan 1D task F4; the dev machine runs at 82-96% memory commit). Pure.
 *
 * <p>A ribbon samples its ramp along its length as a stand-in for age: {@link #rampT} runs from
 * 0.55 at the caster end / oldest point (t=0) to 0.10, the hot core, at the tip / newest point
 * (t=1). The ramp's ALPHA is now included (the other F3 minor: it used to take rgb only), so a
 * ramp's temporal envelope shapes the ribbon too - LIGHTNING, which is mostly gone by mid-life,
 * gives a streak bright at its head that dies away behind it; FIRE stays ~0.85-0.95 opaque.
 */
public final class RibbonShading {

    public static final float CASTER_END_T = 0.55f;
    public static final float TIP_T = 0.10f;

    private RibbonShading() {}

    /** Ramp parameter for ribbon parameter {@code t} (0 = caster end, 1 = tip), t clamped. */
    public static float rampT(float t) {
        return CASTER_END_T - (CASTER_END_T - TIP_T) * Math.max(0f, Math.min(1f, t));
    }

    /**
     * @param reuse returned (overwritten) if it holds at least {@code (segments + 1) * 4} floats,
     *              otherwise a new array is allocated.
     * @return rgba for vertex rows {@code 0..segments} (t = i / segments), rgb = ramp x
     *         brightness clamped to 1, alpha = the ramp's alpha (not brightened).
     */
    public static float[] colorTable(ColorRamp ramp, float brightness, int segments, float[] reuse) {
        int n = Math.max(1, segments);
        int len = (n + 1) * 4;
        float[] out = reuse != null && reuse.length >= len ? reuse : new float[len];
        for (int i = 0; i <= n; i++) {
            float[] rgba = ramp.sample(rampT(i / (float) n));
            out[i * 4] = Math.min(1f, rgba[0] * brightness);
            out[i * 4 + 1] = Math.min(1f, rgba[1] * brightness);
            out[i * 4 + 2] = Math.min(1f, rgba[2] * brightness);
            out[i * 4 + 3] = Math.max(0f, Math.min(1f, rgba[3]));
        }
        return out;
    }
}
