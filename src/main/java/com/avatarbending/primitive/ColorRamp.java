package com.avatarbending.primitive;

import java.util.List;

/**
 * A keyframed colour+alpha ramp over a 0-1 life fraction. Pure logic. The named ramps effects
 * actually use live in {@link VfxRamp}; since Plan 1D task F3 the flame sprite sheet
 * (build_scripts/gen_flame_sprites.py) is greyscale, so these ramps are the only source of
 * colour (build_scripts/preview_fire_fists_vfx.py still hand-mirrors the FIRE stops).
 */
public class ColorRamp {

    public record Stop(float t, float r, float g, float b, float a) {}

    private final Stop[] stops;

    public ColorRamp(Stop... stops) {
        if (stops.length < 2) throw new IllegalArgumentException("need at least 2 stops");
        this.stops = stops.clone();
    }

    /** The keyframes, in order - read-only view for tests and tooling. */
    public List<Stop> stops() {
        return List.of(stops);
    }

    /** @return {r, g, b, a}, each in [0,1]. {@code t} is clamped to [0,1] before sampling. */
    public float[] sample(float t) {
        float ct = Math.max(0f, Math.min(1f, t));
        for (int i = 0; i < stops.length - 1; i++) {
            Stop a = stops[i];
            Stop b = stops[i + 1];
            if (ct >= a.t() && ct <= b.t()) {
                float span = b.t() - a.t();
                float f = span <= 1e-6f ? 0f : (ct - a.t()) / span;
                return new float[] {
                        lerp(a.r(), b.r(), f),
                        lerp(a.g(), b.g(), f),
                        lerp(a.b(), b.b(), f),
                        lerp(a.a(), b.a(), f)
                };
            }
        }
        Stop last = stops[stops.length - 1];
        return new float[] { last.r(), last.g(), last.b(), last.a() };
    }

    private static float lerp(float a, float b, float f) { return a + (b - a) * f; }
}
