package com.avatarbending.core.water;

import java.util.Arrays;

/**
 * The healing-hut trial (water spec 2.2, master trial part one): the mannequins carry human chi
 * paths carved into them, and the trial is "a precision minigame on a mannequin: route water
 * along the carved path, in order, without crossing a branch, against a timer". Pure.
 *
 * <p>Steps are 0..length-1 along the carved route. Touching a branch node, touching a step out of
 * order, or touching anything after the deadline fails. Re-touching the step just traced is
 * harmless (Plan 1E ruling R4: a re-fire of the previous correct step must not reset progress).
 */
public final class ChiPathRoute {

    /** Thirty seconds to trace the whole path. */
    public static final int TIME_LIMIT_TICKS = 600;

    public enum Outcome { CONTINUE, COMPLETED, FAILED_BRANCH, FAILED_ORDER, FAILED_TIMEOUT }

    private final int length;
    private final long deadline;
    private int next = 0;
    private boolean over = false;

    public ChiPathRoute(int length, long startTick) {
        if (length < 1) throw new IllegalArgumentException("a chi path needs at least one node");
        this.length = length;
        this.deadline = startTick + TIME_LIMIT_TICKS;
    }

    public int length() { return length; }

    public int next() { return next; }

    public long deadline() { return deadline; }

    public boolean isOver() { return over; }

    public Outcome touch(int step, boolean branch, long now) {
        if (over) throw new IllegalStateException("the route is over");
        if (now > deadline) {
            over = true;
            return Outcome.FAILED_TIMEOUT;
        }
        if (branch) {
            over = true;
            return Outcome.FAILED_BRANCH;
        }
        if (step == next - 1) return Outcome.CONTINUE;
        if (step != next) {
            over = true;
            return Outcome.FAILED_ORDER;
        }
        next++;
        if (next == length) {
            over = true;
            return Outcome.COMPLETED;
        }
        return Outcome.CONTINUE;
    }

    /** Called from the mannequin's scheduled tick: fails a route whose time has run out. */
    public Outcome expire(long now) {
        if (!over && now > deadline) {
            over = true;
            return Outcome.FAILED_TIMEOUT;
        }
        return Outcome.CONTINUE;
    }

    /** True when {@code steps} is exactly 0..n-1, each once -- a well-carved figure. */
    public static boolean isWellFormed(int[] steps) {
        if (steps.length == 0) return false;
        int[] sorted = steps.clone();
        Arrays.sort(sorted);
        for (int i = 0; i < sorted.length; i++) {
            if (sorted[i] != i) return false;
        }
        return true;
    }
}
