package com.avatarbending.primitive;

/**
 * A small easing set, distinct from playerAnimator's own {@code dev.kosmx.playerAnim.core.util.Ease}
 * (this package must not import playerAnimator). Each curve is the same arithmetic as
 * playerAnimator's {@code dev.kosmx.playerAnim.core.util.Easing} function of the same name
 * (LINEAR = identity, {@code inQuad}, {@code outQuad}, {@code inOutQuad}), verified by javap on the
 * bundled jar, so this mirror and the game produce the same numbers.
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
            // Same double-precision tail as Easing.inOutQuad, so the float result is bit-identical.
            return t < 0.5f ? 2f * t * t : (float) (1.0 - Math.pow(-2f * t + 2f, 2) / 2.0);
        }
        @Override public String jsonName() { return "easeInOutQuad"; }
    };

    /** @param t progress between the two keyframes, clamped to [0,1] by the caller */
    public abstract float apply(float t);

    public abstract String jsonName();
}
