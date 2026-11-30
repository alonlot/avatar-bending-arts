package com.avatarbending.core.creatures;

/**
 * One player's neutral-jing lesson with the badgermoles (creatures spec 3.3, ruling C-4; earth spec
 * master gate beat 2). Pure. Every tick the player stands still within {@link #RANGE} blocks of a
 * sniffing badgermole, without bending, adds to the streak; moving or bending resets it; attacking
 * a badgermole fails the lesson (the streak is lost and cannot restart for {@link #FAIL_TICKS}). At
 * {@link #LESSON_TICKS} (60 s) the lesson completes, once per streak.
 */
public final class BadgermoleLesson {
    public static final int LESSON_TICKS = 60 * 20;
    public static final double RANGE = 4.0;
    public static final int FAIL_TICKS = 30 * 20;

    private int stillTicks;
    private boolean completed;
    private long failedUntil = Long.MIN_VALUE;
    private long lastCounted = Long.MIN_VALUE;

    /** The stillness streak in ticks. */
    public int stillTicks() { return stillTicks; }

    /** Whole seconds of stillness. */
    public int seconds() { return stillTicks / 20; }

    public boolean completed() { return completed; }

    /** The player moved or bent: the streak starts over. */
    public void reset() {
        stillTicks = 0;
        completed = false;
    }

    /** The player attacked a badgermole: the lesson fails. */
    public void fail(long now) {
        reset();
        failedUntil = now + FAIL_TICKS;
    }

    public boolean failed(long now) { return now < failedUntil; }

    /**
     * Counts one tick of stillness beside a sniffing badgermole at game time {@code now} (several
     * badgermoles in the same tick count once). Returns true exactly when the lesson completes.
     */
    public boolean countStill(long now) {
        if (now == lastCounted || failed(now) || completed) return false;
        lastCounted = now;
        stillTicks++;
        if (stillTicks >= LESSON_TICKS) {
            completed = true;
            return true;
        }
        return false;
    }

    /** Test seam: jump the streak forward. */
    public void setStillTicks(int ticks) {
        stillTicks = ticks;
        completed = false;
    }
}
