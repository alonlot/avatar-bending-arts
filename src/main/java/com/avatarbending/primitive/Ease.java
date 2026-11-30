package com.avatarbending.primitive;

/**
 * A small easing set, distinct from playerAnimator's own {@code dev.kosmx.playerAnim.core.util.Ease}
 * (this package must not import playerAnimator). Each curve is the same arithmetic as
 * playerAnimator's {@code dev.kosmx.playerAnim.core.util.Easing} function of the same name
 * (LINEAR = identity, the quads, and the sine/cubic/circ/expo curves listed below), verified by javap on the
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
    },
    // The curves below were added for the Northern Shaolin pass (snaps and breathing loops). Each is
    // the arithmetic of playerAnimator's Easing function of the same name (javap -c on the bundled
    // jar), double-precision tails included; FireFistsClipDriftTest plays the JSON through the real
    // player and compares, so a wrong formula here fails there.
    EASE_IN_OUT_SINE {
        @Override public float apply(float t) { return (float) (-(Math.cos(Math.PI * t) - 1.0) / 2.0); }
        @Override public String jsonName() { return "easeInOutSine"; }
    },
    EASE_IN_CUBIC {
        @Override public float apply(float t) { return t * t * t; }
        @Override public String jsonName() { return "easeInCubic"; }
    },
    EASE_OUT_CUBIC {
        @Override public float apply(float t) { return (float) (1.0 - Math.pow(1f - t, 3.0)); }
        @Override public String jsonName() { return "easeOutCubic"; }
    },
    EASE_OUT_CIRC {
        @Override public float apply(float t) { return (float) Math.sqrt(1.0 - Math.pow(t - 1f, 2.0)); }
        @Override public String jsonName() { return "easeOutCirc"; }
    },
    EASE_OUT_EXPO {
        @Override public float apply(float t) { return t == 1f ? 1f : (float) (1.0 - Math.pow(2.0, -10f * t)); }
        @Override public String jsonName() { return "easeOutExpo"; }
    },
    /** Overshoots the target by about 10% before settling (arms only: never legs or body). */
    EASE_OUT_BACK {
        // Easing.outBack: 1 + c3 (x-1)^3 + c1 (x-1)^2 with c1 = 1.70158f, c3 = c1 + 1, widened to double.
        @Override public float apply(float t) {
            double c1 = 1.70158f, c3 = 2.70158f;
            return (float) (1.0 + c3 * Math.pow(t - 1f, 3.0) + c1 * Math.pow(t - 1f, 2.0));
        }
        @Override public String jsonName() { return "easeOutBack"; }
    };

    /** @param t progress between the two keyframes, clamped to [0,1] by the caller */
    public abstract float apply(float t);

    public abstract String jsonName();
}
