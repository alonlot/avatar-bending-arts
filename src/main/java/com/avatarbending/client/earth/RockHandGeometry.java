package com.avatarbending.client.earth;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure geometry and timing of the Rock Gloves stone hands (earth spec #9): the hands that form on the
 * caster's wrists before the push, and the open/closing fingers of the flying hand. Drawn by
 * {@link RockGlovesHandsLayer} and {@code EarthBlockConstructRenderer}.
 */
final class RockHandGeometry {
    private RockHandGeometry() {}

    /** Ticks the stone takes to form on the wrists (0.3 s). */
    static final int FORM_TICKS = 6;
    /** Ticks the flying hand's fingers take to close once it has grabbed. */
    static final float CLOSE_TICKS = 6f;
    /** Finger curl (degrees, first joint) of the open hand in flight and of the closed grip. */
    static final float OPEN_CURL_DEG = 6f;
    static final float CLOSED_CURL_DEG = 78f;
    /** Fan angle between fingers when fully open (degrees). */
    static final float OPEN_SPREAD_DEG = 9f;
    /** The wrist hands are drawn this much bigger than the plain mitt, so they are seen from the recorder's distance. */
    static final float HAND_SCALE = 1.7f;
    /** Size of the hand once it has grabbed, against the flying one. */
    static final float GRIP_SCALE = 1.5f;
    private static final float AX = -1f;

    /** Finger lengths in hand units, outer to inner: the second is the longest. */
    static final double[] FINGER_LENGTH_D = {0.34, 0.44, 0.40, 0.30};

    /**
     * The 0..1 progress of the wrist hands. During the release clip's first {@code liftTicks} ticks the
     * hands are fully formed (they leave on the push); while charging they form over {@link #FORM_TICKS};
     * otherwise 0. Ticks are -1 when the charge / clip is not running.
     */
    static float formProgress(int chargeHeldTicks, int releaseClipTick, int liftTicks, float partialTick) {
        if (releaseClipTick >= 0 && releaseClipTick <= liftTicks) return 1f;
        if (chargeHeldTicks >= 0) return Math.min(1f, (chargeHeldTicks + partialTick) / FORM_TICKS);
        return 0f;
    }

    /** Stone hand on the wrist, right-arm px: cuff, palm slab, four fingers and a thumb. Empty at progress 0. */
    static List<ArmBox> wristHand(boolean right, float progress) {
        if (progress <= 0f) return List.of();
        List<ArmBox> out = new ArrayList<>();
        out.add(new ArmBox(AX - 2.9f, 7.4f, -2.6f, 5.8f, 1.9f, 5.2f)); // cuff
        out.add(new ArmBox(AX - 2.8f, 9.2f, -2.2f, 5.6f, 3.6f, 3.6f)); // palm
        float[] xs = {-2.1f, -0.7f, 0.7f, 2.1f};
        float[] len = {3.0f, 4.0f, 3.6f, 2.7f};
        for (int i = 0; i < 4; i++) {
            out.add(new ArmBox(AX + xs[i] - 0.65f, 12.8f, -2.0f, 1.3f, len[i], 1.6f));
        }
        out.add(new ArmBox(AX + 2.7f, 9.8f, -2.4f, 1.5f, 3.2f, 1.7f)); // thumb on the inner side
        List<ArmBox> shaped = new ArrayList<>(out.size());
        for (ArmBox b : out) {
            ArmBox s = b.scaledAbout(progress * HAND_SCALE, AX, 8.4f, 0f);
            shaped.add(right ? s : s.mirrored());
        }
        return shaped;
    }

    /** 0 = fingers open (in flight), 1 = closed on the target, from ticks since the grab. */
    static float closeFraction(float ticksSinceGrab) {
        float t = Math.max(0f, Math.min(1f, ticksSinceGrab / CLOSE_TICKS));
        return t * t * (3f - 2f * t);
    }

    /** First-joint curl in degrees for a close fraction. */
    static float proximalCurlDeg(float close) {
        return OPEN_CURL_DEG + (CLOSED_CURL_DEG - OPEN_CURL_DEG) * clamp01(close);
    }

    /** Second-joint curl: follows the first and folds further, so the closed fist tucks its fingertips in. */
    static float distalCurlDeg(float close) {
        return 4f + 1.35f * (CLOSED_CURL_DEG - 4f) * clamp01(close);
    }

    /** Sideways fan between fingers (degrees): open in flight, gone when closed. */
    static float spreadDeg(float close) {
        return OPEN_SPREAD_DEG * (1f - clamp01(close));
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
