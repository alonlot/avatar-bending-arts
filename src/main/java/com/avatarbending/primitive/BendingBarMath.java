package com.avatarbending.primitive;

import com.avatarbending.core.Element;

import java.util.ArrayList;
import java.util.List;

/** Pure layout and timing maths of the bending bar overlay. */
public final class BendingBarMath {
    public static final int SLOTS = 5;
    public static final int SLOT = 20;
    public static final int GAP = 2;
    public static final int TOTAL = SLOTS * SLOT + (SLOTS - 1) * GAP;
    public static final int TOAST_HOLD_TICKS = 10;
    public static final int TOAST_FADE_TICKS = 10;

    private BendingBarMath() {}

    public record Rect(int x, int y, int w, int h) {}

    /**
     * The slot rectangle. Above the hotbar the bar is centred and its bottom edge sits
     * {@code bottomOffset} px above the screen bottom; on the left it is vertical and centred.
     */
    public static Rect slotRect(boolean left, int index, int screenW, int screenH, int bottomOffset) {
        int step = SLOT + GAP;
        if (left) return new Rect(4, (screenH - TOTAL) / 2 + index * step, SLOT, SLOT);
        return new Rect((screenW - TOTAL) / 2 + index * step, screenH - bottomOffset - SLOT, SLOT, SLOT);
    }

    /** The remembered maximum: forgotten at 0, otherwise the largest remaining seen. */
    public static int rememberMax(int remembered, int remaining) {
        return remaining <= 0 ? 0 : Math.max(remembered, remaining);
    }

    /** Fraction of the cooldown still to go, 0..1; the denominator is at least the ability's own cooldown. */
    public static float sweepFraction(int remaining, int rememberedMax, int abilityCooldown) {
        if (remaining <= 0) return 0f;
        int denom = Math.max(Math.max(rememberedMax, abilityCooldown), remaining);
        return Math.min(1f, remaining / (float) denom);
    }

    /** Whole seconds, rounded up; empty when nothing remains. */
    public static String secondsLabel(int remainingTicks) {
        return remainingTicks <= 0 ? "" : Integer.toString((remainingTicks + 19) / 20);
    }

    /** Toast opacity: 1 for the hold time, then a linear fade to 0. */
    public static float toastAlpha(float ageTicks) {
        if (ageTicks < 0f) return 0f;
        if (ageTicks <= TOAST_HOLD_TICKS) return 1f;
        float t = (ageTicks - TOAST_HOLD_TICKS) / TOAST_FADE_TICKS;
        return t >= 1f ? 0f : 1f - t;
    }

    /**
     * Pixel runs {row, x0, x1exclusive} of a size x size box covered by a clockwise sweep that starts
     * at 12 o'clock and spans {@code fraction} of the full turn (judged at pixel centres).
     */
    public static List<int[]> sweepRuns(int size, float fraction) {
        List<int[]> out = new ArrayList<>();
        if (fraction <= 0f) return out;
        double limit = Math.min(1f, fraction) * Math.PI * 2;
        double c = size / 2.0;
        for (int y = 0; y < size; y++) {
            int start = -1;
            for (int x = 0; x <= size; x++) {
                boolean in = false;
                if (x < size) {
                    double dx = x + 0.5 - c, dy = y + 0.5 - c;
                    double a = Math.atan2(dx, -dy);
                    if (a < 0) a += Math.PI * 2;
                    in = fraction >= 1f || a < limit;
                }
                if (in && start < 0) start = x;
                if (!in && start >= 0) { out.add(new int[]{y, start, x}); start = -1; }
            }
        }
        return out;
    }

    /**
     * The next index in direction {@code dir} (+1/-1, wrapping) whose flag is set, starting after
     * {@code current}; -1 when no other index is set.
     */
    public static int step(boolean[] filled, int current, int dir) {
        int n = filled.length;
        int d = dir >= 0 ? 1 : -1;
        for (int k = 1; k < n; k++) {
            int i = ((current + d * k) % n + n) % n;
            if (filled[i]) return i;
        }
        return -1;
    }

    /** Element accent colour (ARGB). */
    public static int elementColor(Element e) {
        if (e == null) return 0xFFFFFFFF;
        return switch (e) {
            case FIRE -> 0xFFF07A2A;
            case WATER -> 0xFF3F8FE0;
            case EARTH -> 0xFF8DB04A;
            case AIR -> 0xFFE8C65A;
            default -> 0xFFFFFFFF;
        };
    }
}
