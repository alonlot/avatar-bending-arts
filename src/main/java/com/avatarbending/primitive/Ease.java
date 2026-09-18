package com.avatarbending.primitive;

/**
 * A small easing set, distinct from playerAnimator's own {@code dev.kosmx.playerAnim.core.util.Ease}.
 * {@link #jsonName()} matches the strings Blockbench writes into its bedrock-format animation
 * export, so a value here and the JSON's {@code "easing"} field for the same keyframe read as
 * the same curve.
 */
public enum Ease {
    LINEAR {
        @Override public float apply(float t) { return t; }
        @Override public String jsonName() { return "linear"; }
    },
    EASE_IN_QUAD {
        @Override public float apply(float t) { return t * t; }
        @Override public String jsonName() { return "easeInQuad"; }
    },
    EASE_OUT_QUAD {
        @Override public float apply(float t) { return 1f - (1f - t) * (1f - t); }
        @Override public String jsonName() { return "easeOutQuad"; }
    },
    EASE_IN_OUT_QUAD {
        @Override public float apply(float t) {
            return t < 0.5f ? 2f * t * t : 1f - (float) Math.pow(-2f * t + 2f, 2) / 2f;
        }
        @Override public String jsonName() { return "easeInOutQuad"; }
    };

    /** @param t progress between the two keyframes, clamped to [0,1] by the caller */
    public abstract float apply(float t);

    public abstract String jsonName();
}
