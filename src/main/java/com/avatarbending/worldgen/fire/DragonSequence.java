package com.avatarbending.worldgen.fire;

/**
 * The 20-step Dancing Dragon sequencing rule, with no Minecraft types so it is unit
 * testable without a game. {@code DancingDragonTrial} is the Minecraft-aware shell around
 * this: it resolves which pedestal a pad belongs to and persists the state; this class only
 * knows "is this the next correct step, arriving in time."
 *
 * <p>Rules (Fire spec section 2 "Master gate - the Dancing Dragon"; plan Task 4; Ruling R4):
 * <ul>
 *   <li>Pads must be stepped 0..19 in ascending order.</li>
 *   <li>More than {@link #MAX_GAP_TICKS} between two consecutive correct steps resets the
 *       attempt before the new step is judged (so a late step 0 still restarts cleanly).</li>
 *   <li>A wrong step resets progress to 0 (or to 1 if the wrong step was pad 0, which
 *       starts a fresh attempt).</li>
 *   <li>Ruling R4: re-firing the pad of the immediately previous correct step inside the gap
 *       window is a no-op - the pad un-powers after its reset ticks and re-fires while the
 *       player still stands on it, which must not wipe the player's own progress. The repeat
 *       does NOT refresh the gap timer, so standing still on one pad cannot stretch the pause
 *       allowed between two consecutive correct steps.</li>
 * </ul>
 */
public class DragonSequence {
    /** Pads (and statues) in one sunstone chamber's form. */
    public static final int TOTAL_STEPS = 20;
    /** 5 seconds allowed between two consecutive correct steps. */
    public static final long MAX_GAP_TICKS = 100L;

    private int progress = 0;
    private long lastStepTick = Long.MIN_VALUE;

    public int progress() { return progress; }

    /** Game tick of the last accepted correct step ({@code Long.MIN_VALUE} before any). */
    public long lastStepTick() { return lastStepTick; }

    /** @return true exactly when this step completes the full 20-step form. */
    public boolean step(int step, long gameTime) {
        boolean tooSlow = progress > 0 && (gameTime - lastStepTick) > MAX_GAP_TICKS;

        if (!tooSlow && progress > 0 && step == progress - 1) {
            return false; // Ruling R4: the same pad re-fired; neither progress nor timer changes
        }

        int expected = tooSlow ? 0 : progress;

        if (step != expected) {
            progress = (step == 0) ? 1 : 0;
            lastStepTick = gameTime;
            return false;
        }

        progress = expected + 1;
        lastStepTick = gameTime;
        if (progress >= TOTAL_STEPS) {
            progress = 0;
            return true;
        }
        return false;
    }

    /**
     * Restores persisted in-flight progress. Out-of-range progress (corrupt or hand-edited
     * data) restores as a fresh attempt rather than a half-finished or already-complete one.
     */
    public void restore(int savedProgress, long savedLastStepTick) {
        if (savedProgress <= 0 || savedProgress >= TOTAL_STEPS) {
            progress = 0;
            lastStepTick = Long.MIN_VALUE;
            return;
        }
        progress = savedProgress;
        lastStepTick = savedLastStepTick;
    }
}
