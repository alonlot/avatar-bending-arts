package com.avatarbending.core.water;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The waterbending scroll's form, figure by figure (water spec section 1): the in-show scroll is
 * drawn from the 24-step Tai Chi form, and the wiki names its postures for figures 1-22. Pakku's
 * awakening drill (section 2.2) makes the student reproduce this sequence as a rhythm challenge,
 * one beat per figure, on eight targets -- one per posture (ruling C-11). Pure: no Minecraft.
 */
public final class WaterScrollForm {

    /** The eight named postures, in the order they first appear on the scroll. */
    public enum Posture {
        /** Figures 1-4: Beginning Posture (Ch'i Shih). */
        BEGINNING_POSTURE,
        /** Figures 5-7: Grasp Sparrow's Tail, Ward-off Left (Lan Ch'iao Wei, P'eng, Tso). */
        WARD_OFF_LEFT,
        /** Figures 8-10: Turn and Strike with Heel (Chuan Shen Teng Chiao). */
        TURN_AND_STRIKE_WITH_HEEL,
        /** Figure 11: Squatting Whip (Tan Pien Hsia Shih). */
        SQUATTING_WHIP,
        /** Figure 12: Brush Left Knee and Twist Step (Tso Lou Hsi Yao Pu). */
        BRUSH_KNEE_AND_TWIST_STEP,
        /** Figures 13-18: Single Whip (Tan Pien). */
        SINGLE_WHIP,
        /** Figures 19-20: Grasp Sparrow's Tail, Press (Lan Ch'iao Wei, Chi). */
        PRESS,
        /** Figures 21-22: Grasp Sparrow's Tail, Push (Lan Ch'iao Wei, An). */
        PUSH
    }

    /** Figures per posture, straight from the spec's table: 4, 3, 3, 1, 1, 6, 2, 2 = 22. */
    private static final int[] FIGURES_PER_POSTURE = {4, 3, 3, 1, 1, 6, 2, 2};

    /** The scroll's 22 figures in order; element i is the posture of figure i + 1. */
    public static final List<Posture> FIGURES;

    static {
        List<Posture> figures = new ArrayList<>();
        Posture[] postures = Posture.values();
        for (int p = 0; p < postures.length; p++) {
            for (int i = 0; i < FIGURES_PER_POSTURE[p]; i++) figures.add(postures[p]);
        }
        FIGURES = Collections.unmodifiableList(figures);
    }

    public static final int POSTURE_COUNT = Posture.values().length;

    /** A compile-time constant for GameTest timeouts; the unit test pins it to FIGURES.size(). */
    public static final int FIGURE_COUNT = 22;

    private WaterScrollForm() {}

    /** The posture of figure {@code index} (0-based), as the target index the drill lights. */
    public static int postureIndexOfFigure(int index) {
        return FIGURES.get(index).ordinal();
    }
}
