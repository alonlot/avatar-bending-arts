package com.avatarbending.primitive;

/**
 * Client-side bookkeeping for a predicted slot switch: the client changes its own active slot at
 * once and keeps that while a server sync older than the switch (ack below the pending sequence)
 * is still in flight. A prediction older than {@link #MAX_AGE_TICKS} is dropped.
 */
public final class SlotPrediction {
    public static final int MAX_AGE_TICKS = 40;

    private int seqCounter;
    private int pendingSeq;
    private int predictedSlot = -1;
    private int predictedTick;

    /** The next sequence, always above both our own counter and the last ack the server synced (survives relogs). */
    public int nextSeq(int lastAck) {
        seqCounter = Math.max(seqCounter, lastAck) + 1;
        return seqCounter;
    }

    public void predict(int slot, int seq, int nowTick) {
        predictedSlot = slot;
        pendingSeq = seq;
        predictedTick = nowTick;
    }

    public boolean hasPending() { return pendingSeq > 0; }
    public int pendingSeq() { return pendingSeq; }
    public int predictedSlot() { return predictedSlot; }

    /** True if the predicted values must survive a sync carrying {@code ackSeqFromServer}; otherwise clears. */
    public boolean keepPrediction(int ackSeqFromServer, int nowTick) {
        int age = nowTick - predictedTick; // negative: the clock restarted (new world), so expired
        boolean keep = pendingSeq > 0 && ackSeqFromServer < pendingSeq && age >= 0 && age <= MAX_AGE_TICKS;
        if (!keep) clear();
        return keep;
    }

    public void clear() {
        pendingSeq = 0;
        predictedSlot = -1;
    }
}
