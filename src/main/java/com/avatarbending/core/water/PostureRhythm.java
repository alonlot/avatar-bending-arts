package com.avatarbending.core.water;

/**
 * The beat engine of Pakku's awakening drill (water spec 2.2: "reproduce the 24-step sequence
 * on moving targets ... performed as a rhythm challenge"). One figure per beat: the target of the
 * figure's posture lights, and the student must strike it before the next beat. A strike on any
 * other target, or a beat that passes unstruck, ends the drill. Striking the last figure passes.
 *
 * <p>Pure and tick-free: the caller ({@code worldgen/water/AwakeningDrill}) calls
 * {@link #onBeat()} from the lectern's scheduled tick every {@link #BEAT_TICKS}.
 */
public final class PostureRhythm {

    /** One figure every 1.5 seconds -- the tempo of the drill. */
    public static final int BEAT_TICKS = 30;

    public enum Outcome { CONTINUE, PASSED, FAILED_WRONG_TARGET, FAILED_MISSED_BEAT }

    private int figure = 0;
    private boolean struck = false;
    private boolean over = false;

    public int figure() { return figure; }

    public boolean struckThisBeat() { return struck; }

    public boolean isOver() { return over; }

    /** The posture index (0..7) whose target should be lit for the current figure. */
    public int expectedPosture() {
        return WaterScrollForm.postureIndexOfFigure(figure);
    }

    /** The student struck the target of {@code posture}. */
    public Outcome onStrike(int posture) {
        if (over) throw new IllegalStateException("the drill is over");
        if (posture != expectedPosture()) {
            over = true;
            return Outcome.FAILED_WRONG_TARGET;
        }
        if (struck) return Outcome.CONTINUE; // a second strike on the same beat is not a new figure
        struck = true;
        if (figure == WaterScrollForm.FIGURES.size() - 1) {
            over = true;
            return Outcome.PASSED;
        }
        return Outcome.CONTINUE;
    }

    /** The beat ended: advance to the next figure, or fail if this one went unstruck. */
    public Outcome onBeat() {
        if (over) throw new IllegalStateException("the drill is over");
        if (!struck) {
            over = true;
            return Outcome.FAILED_MISSED_BEAT;
        }
        figure++;
        struck = false;
        return Outcome.CONTINUE;
    }
}
