package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;

import java.util.function.IntPredicate;

/**
 * The thirty-six tiers (spec 4 stage 2; canon: "passes thirty-six tiers"). Tier index =
 * kind.ordinal() * 4 + level. Levels of one kind are cleared in order. Pure.
 */
public final class TierLadder {
    public static final int LEVELS = 4;
    public static final int TOTAL = 36;
    /** Ruling R-ADEPT. */
    public static final int ADEPT_THRESHOLD = 6;
    /** Ruling R-TIERS: the invention path opens at 30 cleared tiers. */
    public static final int INVENTION_THRESHOLD = 30;

    static {
        if (TrialKind.values().length * LEVELS != TOTAL) {
            throw new IllegalStateException("R-TIERS: kinds x levels must equal 36");
        }
    }

    private TierLadder() {}

    public static int index(TrialKind kind, int level) {
        if (level < 0 || level >= LEVELS) throw new IllegalArgumentException("level " + level);
        return kind.ordinal() * LEVELS + level;
    }

    public static TrialKind kindOf(int index) { return TrialKind.values()[index / LEVELS]; }

    public static int levelOf(int index) { return index % LEVELS; }

    /** The lowest level of {@code kind} not yet cleared, or -1 when all four are. */
    public static int nextLevel(TrialKind kind, IntPredicate isCleared) {
        for (int level = 0; level < LEVELS; level++) {
            if (!isCleared.test(index(kind, level))) return level;
        }
        return -1;
    }

    /** Never lowers a rank and never grants MASTER (only the anointing does). */
    public static MasteryTier rankAfter(int clearedCount, MasteryTier current) {
        if (current == MasteryTier.NOVICE && clearedCount >= ADEPT_THRESHOLD) return MasteryTier.ADEPT;
        return current;
    }
}
