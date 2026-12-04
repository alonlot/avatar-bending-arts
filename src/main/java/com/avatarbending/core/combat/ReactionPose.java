package com.avatarbending.core.combat;

/**
 * The body tilt the client draws for a reacting entity (mobs always; players on top of their
 * clips). Pure; degrees about the horizontal axis across the facing, negative = leaning back.
 */
public final class ReactionPose {
    public static final float FLINCH_TILT = -16f;
    public static final float SKID_TILT = -10f;
    public static final float FALL_TILT = -40f;
    public static final float LYING_TILT = -90f;
    /** How far the body is lifted when lying, so the thickness does not sink into the floor. */
    public static final float LYING_LIFT = 0.25f;

    public record Pose(float tiltDegrees, float lift) {}

    private ReactionPose() {}

    /**
     * @param ticksInPhase ticks since the phase began, plus the render partial
     * @param phaseLength the phase's length (AIRBORNE: its cap)
     */
    public static Pose of(ReactionPhase phase, float ticksInPhase, int phaseLength) {
        float t = Math.max(0f, ticksInPhase);
        switch (phase) {
            case FLINCH: return new Pose(bump(FLINCH_TILT, t, phaseLength), 0f);
            case SKID: return new Pose(bump(SKID_TILT, t, phaseLength), 0f);
            case AIRBORNE: return lifted(lerp(0f, FALL_TILT, smooth(t / 5f)));
            case SLIDE: return lifted(lerp(FALL_TILT, LYING_TILT, smooth(t / 3f)));
            case DOWN: return lifted(LYING_TILT);
            case GETUP: return lifted(lerp(LYING_TILT, 0f, smooth(t / Math.max(1, phaseLength))));
            default: return new Pose(0f, 0f);
        }
    }

    private static Pose lifted(float tilt) {
        return new Pose(tilt, LYING_LIFT * Math.min(1f, Math.abs(tilt) / Math.abs(LYING_TILT)));
    }

    /** Out fast (first quarter), back slowly: a jerk, not a sway. */
    private static float bump(float peak, float t, int length) {
        float p = Math.min(1f, t / Math.max(1, length));
        float shape = p < 0.25f ? smooth(p / 0.25f) : 1f - smooth((p - 0.25f) / 0.75f);
        return peak * shape;
    }

    private static float smooth(float x) {
        float c = Math.max(0f, Math.min(1f, x));
        return c * c * (3f - 2f * c);
    }

    private static float lerp(float a, float b, float k) { return a + (b - a) * k; }
}
