package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GiftLedgerTest {

    @Test
    void aFirstGiftIsCreditedInFull() {
        GiftLedger.Result r = GiftLedger.give(10, 0);
        assertEquals(10, r.credited());
        assertEquals(0, r.receivedAfter());
    }

    @Test
    void givingBackWhatWasReceivedEarnsNothing() {
        GiftLedger.Result r = GiftLedger.give(10, 10);
        assertEquals(0, r.credited());
        assertEquals(0, r.receivedAfter(), "the balance is settled");
    }

    @Test
    void onlyTheExcessOverWhatWasReceivedCounts() {
        assertEquals(3, GiftLedger.give(8, 5).credited());
        GiftLedger.Result partial = GiftLedger.give(4, 9);
        assertEquals(0, partial.credited());
        assertEquals(5, partial.receivedAfter(), "the rest of the balance stays open");
    }

    @Test
    void aGiveAndTakeBackLoopCreditsOnlyTheFirstGift() {
        int received = 0;
        int credited = 0;
        for (int round = 0; round < 20; round++) {
            GiftLedger.Result r = GiftLedger.give(10, received);
            credited += r.credited();
            received = GiftLedger.receive(r.receivedAfter(), 10); // the partner tosses it back
        }
        assertEquals(10, credited);
    }

    @Test
    void garbageInputsAreClamped() {
        assertEquals(0, GiftLedger.give(-5, 3).credited());
        assertEquals(4, GiftLedger.give(4, -9).credited());
        assertEquals(Integer.MAX_VALUE, GiftLedger.receive(Integer.MAX_VALUE, 5), "saturates");
        assertEquals(7, GiftLedger.receive(-1, 7));
    }
}
