package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class HitTrackerTest {
    @Test
    void firstHitOnAnIdSucceeds() {
        HitTracker t = new HitTracker();
        UUID id = UUID.randomUUID();
        assertTrue(t.tryHit(id));
    }

    @Test
    void secondHitOnTheSameIdFails() {
        HitTracker t = new HitTracker();
        UUID id = UUID.randomUUID();
        t.tryHit(id);
        assertFalse(t.tryHit(id));
    }

    @Test
    void differentIdsAreIndependent() {
        HitTracker t = new HitTracker();
        assertTrue(t.tryHit(UUID.randomUUID()));
        assertTrue(t.tryHit(UUID.randomUUID()));
        assertEquals(2, t.count());
    }

    @Test
    void resetClearsEveryId() {
        HitTracker t = new HitTracker();
        UUID id = UUID.randomUUID();
        t.tryHit(id);
        t.reset();
        assertTrue(t.tryHit(id));
        assertEquals(1, t.count());
    }
}
