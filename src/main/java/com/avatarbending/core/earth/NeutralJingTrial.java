package com.avatarbending.core.earth;

import java.util.Random;

/**
 * The badgermole master gate (earth spec 3), beats 2 and 3, as a pure per-student state machine.
 * Beat 1 (enter without light) is enforced by the cavern itself; this model only asks whether the
 * student is in the dark when the trial begins.
 *
 * <pre>
 * IDLE --enters the chamber in the dark--> LISTENING
 * LISTENING --Jing meter full and held full LISTEN_FULL_TICKS--> COPY
 * COPY --steps on the four pulsed pads in order--> PASSED
 * </pre>
 *
 * <ul>
 *   <li>Beat 2, neutral jing: the student stands still until the {@link JingMeter} is full and
 *   then keeps it full for {@link #LISTEN_FULL_TICKS} (the meter itself fills in five seconds; the
 *   spec's "several minutes ... should not be softened" is the hold). Moving drains the meter,
 *   which only restarts the hold. Any attack or cast ({@link #interrupt}) or leaving the chamber
 *   fails the trial: back to IDLE (the controller re-stamps the maze on every failure).</li>
 *   <li>Beat 3, copy the badgermoles: four distinct pads in a random order are shown one by one
 *   ({@link Event#PULSE}); the student steps on them in that order. A wrong pad, or running past
 *   {@link #COPY_TIME_LIMIT_TICKS} after the last pulse, restarts beat 3 only, with a new
 *   order. The same pad again (standing on the pad just matched) is ignored.</li>
 * </ul>
 * Game time can be any long; the model never assumes a positive clock.
 */
public final class NeutralJingTrial {
    public enum Phase { IDLE, LISTENING, COPY, PASSED }

    public enum Event { NONE, BEGAN, LEFT, FAILED, JING_FULL, PULSE, MATCH, WRONG_PAD, TIMED_OUT, PASSED }

    /** Two minutes held at full Jing, after the meter's own fill. */
    public static final int LISTEN_FULL_TICKS = 2400;
    public static final int SEQUENCE_LENGTH = 4;
    /** From "the earth is still" (or a beat-3 restart) to the first pulse. */
    public static final int LEAD_IN_TICKS = 40;
    public static final int PULSE_INTERVAL_TICKS = 30;
    /** Time to finish the copy, counted from the last pulse. */
    public static final int COPY_TIME_LIMIT_TICKS = 400;

    private final int padCount;
    private final Random random;
    private Phase phase = Phase.IDLE;
    private int[] sequence = new int[0];
    private int pulsesShown;
    private int matched;
    private long showStart;
    private int lastPulsedPad = -1;

    public NeutralJingTrial(int padCount, long seed) {
        if (padCount < SEQUENCE_LENGTH) throw new IllegalArgumentException("need at least " + SEQUENCE_LENGTH + " pads");
        this.padCount = padCount;
        this.random = new Random(seed);
    }

    /**
     * One server tick for this student.
     *
     * @param inChamber     the student is inside the den
     * @param dark          the student carries no light (only checked when the trial begins)
     * @param jingFull      {@link JingMeter#full()}
     * @param jingFullTicks {@link JingMeter#fullTicks()}
     */
    public Event tick(long now, boolean inChamber, boolean dark, boolean jingFull, int jingFullTicks) {
        switch (phase) {
            case IDLE -> {
                if (!inChamber || !dark) return Event.NONE;
                phase = Phase.LISTENING;
                return Event.BEGAN;
            }
            case LISTENING -> {
                if (!inChamber) {
                    reset();
                    return Event.LEFT;
                }
                if (jingFull && jingFullTicks >= LISTEN_FULL_TICKS) {
                    phase = Phase.COPY;
                    newSequence(now);
                    return Event.JING_FULL;
                }
                return Event.NONE;
            }
            case COPY -> {
                if (!inChamber) {
                    reset();
                    return Event.LEFT;
                }
                if (pulsesShown < SEQUENCE_LENGTH) {
                    if (now - showStart >= (long) pulsesShown * PULSE_INTERVAL_TICKS) {
                        lastPulsedPad = sequence[pulsesShown++];
                        return Event.PULSE;
                    }
                    return Event.NONE;
                }
                if (now - lastPulseTick() > COPY_TIME_LIMIT_TICKS) {
                    newSequence(now);
                    return Event.TIMED_OUT;
                }
                return Event.NONE;
            }
            default -> {
                return Event.NONE;
            }
        }
    }

    /** The student stepped onto pad {@code pad} (called when the pad under them changes). */
    public Event step(long now, int pad) {
        if (phase != Phase.COPY || pad < 0) return Event.NONE;
        if (matched > 0 && pad == sequence[matched - 1]) return Event.NONE;
        if (pad != sequence[matched]) {
            newSequence(now);
            return Event.WRONG_PAD;
        }
        matched++;
        if (matched >= SEQUENCE_LENGTH) {
            phase = Phase.PASSED;
            return Event.PASSED;
        }
        return Event.MATCH;
    }

    /** An attack or a cast: "any attack, any bending ... fails the trial and resets it". */
    public Event interrupt() {
        if (phase != Phase.LISTENING && phase != Phase.COPY) return Event.NONE;
        reset();
        return Event.FAILED;
    }

    private void newSequence(long now) {
        int[] pads = new int[padCount];
        for (int i = 0; i < padCount; i++) pads[i] = i;
        for (int i = padCount - 1; i > 0; i--) {          // Fisher-Yates
            int j = random.nextInt(i + 1);
            int t = pads[i];
            pads[i] = pads[j];
            pads[j] = t;
        }
        sequence = java.util.Arrays.copyOf(pads, SEQUENCE_LENGTH);
        pulsesShown = 0;
        matched = 0;
        lastPulsedPad = -1;
        showStart = now + LEAD_IN_TICKS;
    }

    private void reset() {
        phase = Phase.IDLE;
        sequence = new int[0];
        pulsesShown = 0;
        matched = 0;
        lastPulsedPad = -1;
    }

    private long lastPulseTick() {
        return showStart + (long) (SEQUENCE_LENGTH - 1) * PULSE_INTERVAL_TICKS;
    }

    public Phase phase() { return phase; }
    public int[] sequence() { return sequence.clone(); }
    public int matched() { return matched; }
    public int pulsesShown() { return pulsesShown; }
    /** The pad of the latest {@link Event#PULSE}; -1 before the first pulse of a sequence. */
    public int lastPulsedPad() { return lastPulsedPad; }
    /** The tick of the first pulse of the current sequence. */
    public long showStart() { return showStart; }
    /** Past this tick (exclusive) the current copy attempt times out. */
    public long copyDeadline() { return lastPulseTick() + COPY_TIME_LIMIT_TICKS; }
    public boolean active() { return phase == Phase.LISTENING || phase == Phase.COPY; }
}
