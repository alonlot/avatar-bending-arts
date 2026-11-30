package com.avatarbending.core.earth;

import java.util.Random;

/**
 * The badgermole master gate (earth spec 3), beats 2 and 3, as a pure per-student state machine.
 * Beat 1 (enter without light) is enforced by the cavern. See plan Task 9 for the rulings.
 *
 * <p>IDLE --in chamber--> WAITING --3600 still ticks + full Jing--> FOLLOWING --5 matched stamps-->
 * COMPLETE. Moving restarts the wait; a guess or a missed stamp restarts the follow; only
 * {@link #fail(long)} (attack, bending, forcing a passage) resets the trial, with a cooldown.
 */
public final class NeutralJingTrialModel {
    public enum Phase { IDLE, WAITING, FOLLOWING, COMPLETE }

    public enum Event { NONE, BEGAN, LEFT, STILLNESS_BROKEN, JING_FULL, STAMP, MATCH, MISMATCH, COMPLETED, FAILED }

    /** Three full minutes of stillness: "several minutes ... it should not be softened". */
    public static final int REQUIRED_STILL_TICKS = 3600;
    /** Horizontal blocks per tick below which the student counts as still. */
    public static final double STILL_EPSILON = 0.05;
    public static final int SEQUENCE_LENGTH = 5;
    public static final int LEAD_DELAY_TICKS = 60;
    public static final int MATCH_WINDOW_TICKS = 160;
    public static final int FAIL_COOLDOWN_TICKS = 200;
    /** "Not stamped" sentinel; game times may be any long, so no small number will do. */
    public static final long NO_STAMP = Long.MIN_VALUE;

    private final int padCount;
    private Phase phase = Phase.IDLE;
    private int stillTicks;
    private long seed;
    private int[] sequence = new int[0];
    private int followIndex;
    private long stampTick = NO_STAMP;
    private long readyTick;
    private int lastMatchedPad = -1;
    private long cooldownUntil = Long.MIN_VALUE;

    public NeutralJingTrialModel(int padCount, long seed) {
        if (padCount < 2) throw new IllegalArgumentException("need at least two pads");
        this.padCount = padCount;
        this.seed = seed;
    }

    public Event tick(long now, boolean inChamber, double movedHorizontal, boolean jingFull) {
        switch (phase) {
            case IDLE -> {
                if (!inChamber || now < cooldownUntil) return Event.NONE;
                phase = Phase.WAITING;
                stillTicks = 0;
                return Event.BEGAN;
            }
            case WAITING -> {
                if (!inChamber) {
                    toIdle();
                    return Event.LEFT;
                }
                if (movedHorizontal > STILL_EPSILON) {
                    boolean had = stillTicks > 0;
                    stillTicks = 0;
                    return had ? Event.STILLNESS_BROKEN : Event.NONE;
                }
                if (stillTicks < REQUIRED_STILL_TICKS) stillTicks++;
                if (stillTicks >= REQUIRED_STILL_TICKS && jingFull) {
                    startFollowing(now);
                    return Event.JING_FULL;
                }
                return Event.NONE;
            }
            case FOLLOWING -> {
                if (!inChamber) {
                    toIdle();
                    return Event.LEFT;
                }
                if (stampTick == NO_STAMP) {
                    if (now >= readyTick) {
                        stampTick = now;
                        return Event.STAMP;
                    }
                    return Event.NONE;
                }
                if (now - stampTick > MATCH_WINDOW_TICKS) {
                    restartFollowing(now);
                    return Event.MISMATCH;
                }
                return Event.NONE;
            }
            default -> {
                return Event.NONE;
            }
        }
    }

    public Event step(long now, int pad) {
        if (phase != Phase.FOLLOWING || pad == lastMatchedPad || stampTick == NO_STAMP) return Event.NONE;
        if (pad != currentPad() || now - stampTick > MATCH_WINDOW_TICKS) {
            restartFollowing(now);
            return Event.MISMATCH;
        }
        lastMatchedPad = pad;
        followIndex++;
        stampTick = NO_STAMP;
        if (followIndex >= sequence.length) {
            phase = Phase.COMPLETE;
            return Event.COMPLETED;
        }
        readyTick = now + LEAD_DELAY_TICKS;
        return Event.MATCH;
    }

    public Event fail(long now) {
        if (phase != Phase.WAITING && phase != Phase.FOLLOWING) return Event.NONE;
        toIdle();
        cooldownUntil = now + FAIL_COOLDOWN_TICKS;
        seed++;
        return Event.FAILED;
    }

    private void startFollowing(long now) {
        phase = Phase.FOLLOWING;
        sequence = sequenceFor(seed, padCount);
        followIndex = 0;
        stampTick = NO_STAMP;
        readyTick = now + LEAD_DELAY_TICKS;
        lastMatchedPad = -1;
    }

    private void restartFollowing(long now) {
        seed++;
        startFollowing(now);
    }

    private void toIdle() {
        phase = Phase.IDLE;
        stillTicks = 0;
        followIndex = 0;
        stampTick = NO_STAMP;
        lastMatchedPad = -1;
        sequence = new int[0];
    }

    public static int[] sequenceFor(long seed, int padCount) {
        Random random = new Random(seed);
        int[] out = new int[SEQUENCE_LENGTH];
        int previous = -1;
        for (int i = 0; i < SEQUENCE_LENGTH; i++) {
            int pad;
            do {
                pad = random.nextInt(padCount);
            } while (pad == previous);
            out[i] = pad;
            previous = pad;
        }
        return out;
    }

    /** The pad the lead is walking to or has stamped; -1 outside the follow. */
    public int currentPad() {
        return phase == Phase.FOLLOWING && followIndex < sequence.length ? sequence[followIndex] : -1;
    }

    public boolean isStudent() {
        return phase == Phase.WAITING || phase == Phase.FOLLOWING;
    }

    public Phase phase() { return phase; }
    public int stillTicks() { return stillTicks; }
    public long seed() { return seed; }
    public int followIndex() { return followIndex; }
    public long stampTick() { return stampTick; }
    public long readyTick() { return readyTick; }
    public int lastMatchedPad() { return lastMatchedPad; }
    public long cooldownUntil() { return cooldownUntil; }
    public int padCount() { return padCount; }
    public int[] sequence() { return sequence.clone(); }

    public static NeutralJingTrialModel restore(int padCount, Phase phase, int stillTicks, long seed, int followIndex,
                                                long stampTick, long readyTick, int lastMatchedPad, long cooldownUntil) {
        NeutralJingTrialModel m = new NeutralJingTrialModel(padCount, seed);
        m.phase = phase;
        m.stillTicks = stillTicks;
        m.followIndex = followIndex;
        m.stampTick = stampTick;
        m.readyTick = readyTick;
        m.lastMatchedPad = lastMatchedPad;
        m.cooldownUntil = cooldownUntil;
        m.sequence = phase == Phase.FOLLOWING || phase == Phase.COMPLETE ? sequenceFor(seed, padCount) : new int[0];
        return m;
    }
}
