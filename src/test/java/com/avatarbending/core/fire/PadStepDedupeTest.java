package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PadStepDedupeTest {
    private static final int WINDOW = 10;
    private static final long PAD_A = 100L;
    private static final long PAD_B = 200L;

    @Test
    void aSecondPlayerOnTheSamePadInTheSameTickAlsoFires() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        assertTrue(d.tryFire(UUID.randomUUID(), PAD_A, 50));
        assertTrue(d.tryFire(UUID.randomUUID(), PAD_A, 50), "another player's fire must never block this one");
    }

    @Test
    void thePlayerWhoJustFiredAPadDoesNotFireItAgainEveryTick() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        UUID p = UUID.randomUUID();
        assertTrue(d.tryFire(p, PAD_A, 50));
        for (long t = 51; t < 50 + WINDOW; t++) assertFalse(d.tryFire(p, PAD_A, t), "tick " + t);
    }

    @Test
    void aPlayerStillStandingRefiresWhenTheWindowIsOver() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        UUID p = UUID.randomUUID();
        assertTrue(d.tryFire(p, PAD_A, 50));
        assertTrue(d.tryFire(p, PAD_A, 50 + WINDOW), "after the reset period the standing player re-fires (R4 absorbs it)");
        assertFalse(d.tryFire(p, PAD_A, 50 + WINDOW + 1));
    }

    @Test
    void anotherPadAlwaysFiresAndReplacesTheOldEntry() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        UUID p = UUID.randomUUID();
        assertTrue(d.tryFire(p, PAD_A, 50));
        assertTrue(d.tryFire(p, PAD_B, 51));
        assertTrue(d.tryFire(p, PAD_A, 52), "back to the first pad is a new entry");
        assertEquals(1, d.size(), "one entry per player");
    }

    @Test
    void forgetAllowsAnImmediateFireAfterALogin() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        UUID p = UUID.randomUUID();
        assertTrue(d.tryFire(p, PAD_A, 50));
        d.forget(p);
        assertEquals(0, d.size());
        assertTrue(d.tryFire(p, PAD_A, 51));
    }

    @Test
    void aClockThatWentBackDoesNotBlockAPlayerForever() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        UUID p = UUID.randomUUID();
        assertTrue(d.tryFire(p, PAD_A, 5000));
        assertTrue(d.tryFire(p, PAD_A, 10), "a world whose game time is earlier than the stored tick");
    }

    @Test
    void theTableIsBoundedWhateverTheNumberOfPlayers() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        for (int i = 0; i < PadStepDedupe.MAX_ENTRIES * 3; i++) {
            assertTrue(d.tryFire(UUID.randomUUID(), PAD_A, 1000 + i / 4));
            assertTrue(d.size() <= PadStepDedupe.MAX_ENTRIES, "size " + d.size() + " at " + i);
        }
    }

    @Test
    void expiredEntriesArePrunedBeforeAFullTableIsCleared() {
        PadStepDedupe d = new PadStepDedupe(WINDOW);
        UUID recent = UUID.randomUUID();
        for (int i = 0; i < PadStepDedupe.MAX_ENTRIES - 1; i++) d.tryFire(UUID.randomUUID(), PAD_A, 0);
        assertTrue(d.tryFire(recent, PAD_A, 1000));
        assertEquals(PadStepDedupe.MAX_ENTRIES, d.size());
        assertTrue(d.tryFire(UUID.randomUUID(), PAD_B, 1000), "a new player when full prunes the expired ones");
        assertEquals(2, d.size(), "only the two recent fires survive the prune");
        assertFalse(d.tryFire(recent, PAD_A, 1001), "a recent entry survived the prune and still dedupes");
    }
}
