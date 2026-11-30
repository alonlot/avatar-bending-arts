package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MeltQueueTest {
    @Test
    void dueEntriesComeOutInDueOrderAndOnlyWhenDue() {
        MeltQueue q = new MeltQueue();
        q.schedule(1L, 300L, false);
        q.schedule(2L, 100L, true);
        q.schedule(3L, 200L, false);
        assertTrue(q.pollDue(99L, 10).isEmpty());
        List<MeltQueue.Entry> due = q.pollDue(250L, 10);
        assertEquals(List.of(2L, 3L), due.stream().map(MeltQueue.Entry::pos).toList());
        assertTrue(due.get(0).revertToWater());
        assertEquals(1, q.size());
    }

    @Test
    void reschedulingAPositionReplacesTheOldEntry() {
        MeltQueue q = new MeltQueue();
        q.schedule(7L, 100L, false);
        q.schedule(7L, 500L, true);
        assertTrue(q.pollDue(200L, 10).isEmpty(), "the stale 100-tick entry must not fire");
        List<MeltQueue.Entry> due = q.pollDue(500L, 10);
        assertEquals(1, due.size());
        assertTrue(due.get(0).revertToWater());
    }

    @Test
    void cancelRemovesAndMaxBoundsOnePass() {
        MeltQueue q = new MeltQueue();
        for (long p = 0; p < 10; p++) q.schedule(p, 10L, false);
        assertTrue(q.cancel(3L));
        assertFalse(q.isScheduled(3L));
        assertEquals(4, q.pollDue(10L, 4).size());
        assertEquals(5, q.size());
        assertEquals(5, q.pollDue(10L, 100).size());
        assertEquals(0, q.size());
    }
}
