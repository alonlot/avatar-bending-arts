package com.avatarbending.primitive.vfx;

/**
 * Which camera shakes reach the viewer (fight-feel spec section 0: shake only for earthquakes, big landings and
 * explosions close to the camera; every other hit uses a flash). Pure.
 *
 * <p>Strength and radius alone cannot tell a heavy hit from an explosion (the survey in
 * {@code docs/superpowers/sdd/fight-feel/core-shake-survey.md} has hits at 0.45 / 28 blocks and explosions at
 * 0.2 / 12), so each shake carries a {@link Kind}; {@link Kind#HIT} is the default and never shakes.
 * Mirrors {@code VfxSpec.ShakeKind} (same names), kept separate so this class stays free of the ability package.
 */
public final class ShakePolicy {
    private ShakePolicy() {}

    public enum Kind { HIT, EARTHQUAKE, LANDING, EXPLOSION }

    /** Weakest strength each event kind still shakes with. */
    public static float minStrength(Kind kind) {
        return switch (kind) {
            case HIT -> Float.POSITIVE_INFINITY;
            case EARTHQUAKE -> 0.15f;
            case LANDING, EXPLOSION -> 0.2f;
        };
    }

    /** Farthest the camera may be (blocks) and still shake; also capped by the impulse's own radius. */
    public static float closeReach(Kind kind) {
        return switch (kind) {
            case HIT -> 0f;
            case EARTHQUAKE -> 40f;
            case LANDING -> 16f;
            case EXPLOSION -> 24f;
        };
    }

    /** Whether a shake of this kind, strength and radius can shake a camera {@code distance} blocks away. */
    public static boolean admits(Kind kind, float strength, float radius, double distance) {
        if (kind == null || kind == Kind.HIT) return false;
        if (!(strength >= minStrength(kind))) return false;
        return distance >= 0.0 && distance < Math.min(radius, closeReach(kind));
    }

    /**
     * The trauma a shake adds for a camera {@code distance} blocks away: 0 for a filtered shake, otherwise
     * {@link CameraShake#attenuate} (quadratic falloff to the reach).
     */
    public static float trauma(Kind kind, float strength, float radius, double distance) {
        if (!admits(kind, strength, radius, distance)) return 0f;
        return CameraShake.attenuate(strength, distance, Math.min(radius, closeReach(kind)));
    }
}
