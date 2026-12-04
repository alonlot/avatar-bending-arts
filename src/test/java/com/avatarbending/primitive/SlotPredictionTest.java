package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SlotPredictionTest {
    @Test
    void seqIncreases() {
        SlotPrediction p = new SlotPrediction();
        assertEquals(1, p.nextSeq(0));
        assertEquals(2, p.nextSeq(0));
    }

    @Test
    void seqIsSeededFromTheSyncedAck() {
        SlotPrediction p = new SlotPrediction();
        assertEquals(51, p.nextSeq(50));
        assertEquals(52, p.nextSeq(10));
        assertEquals(101, p.nextSeq(100));
    }

    @Test
    void keepsWhileAckIsOlder() {
        SlotPrediction p = new SlotPrediction();
        int seq = p.nextSeq(0);
        p.predict(3, seq, 100);
        assertTrue(p.keepPrediction(0, 105));
        assertTrue(p.hasPending());
        assertFalse(p.keepPrediction(seq, 106));
        assertFalse(p.hasPending());
    }

    @Test
    void dropsAfterFortyTicks() {
        SlotPrediction p = new SlotPrediction();
        p.predict(1, p.nextSeq(0), 100);
        assertTrue(p.keepPrediction(0, 140));
        assertFalse(p.keepPrediction(0, 141));
        assertFalse(p.hasPending());
    }

    @Test
    void nothingPendingNeverKeeps() {
        assertFalse(new SlotPrediction().keepPrediction(0, 0));
    }

    @Test
    void clearForgets() {
        SlotPrediction p = new SlotPrediction();
        p.predict(2, p.nextSeq(0), 0);
        p.clear();
        assertFalse(p.keepPrediction(0, 1));
        assertEquals(-1, p.predictedSlot());
    }

    @Test
    void aNegativeAgeIsExpired() {
        SlotPrediction p = new SlotPrediction();
        int seq = p.nextSeq(0);
        p.predict(2, seq, 500);
        assertFalse(p.keepPrediction(0, 3)); // the clock restarted
        assertFalse(p.hasPending());
    }
}
