package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ChargeTrackerTest {
    private static final String FISTS = "avatarbending:fire_fists";

    @Test
    void beginThenGetReturnsTheStateAndStopRemovesIt() {
        ChargeTracker t = new ChargeTracker();
        assertNull(t.get(7));
        t.begin(7, FISTS);
        assertEquals(FISTS, t.get(7).abilityId());
        assertTrue(t.stop(7));
        assertNull(t.get(7));
        assertFalse(t.stop(7), "stopping a player who is not charging is a no-op");
    }

    @Test
    void aNewBeginStartsAFreshStateSoTheLoopCanHandOffAgain() {
        ChargeTracker t = new ChargeTracker();
        t.begin(7, FISTS).markLoopStarted();
        t.get(7).tickHeld();
        t.begin(7, FISTS);
        assertFalse(t.get(7).loopStarted());
        assertEquals(0, t.get(7).heldTicks());
    }

    @Test
    void chargesOfOtherPlayersAreIndependent() {
        ChargeTracker t = new ChargeTracker();
        t.begin(1, FISTS);
        t.begin(2, FISTS).markLoopStarted();
        t.stop(1);
        assertNull(t.get(1));
        assertTrue(t.get(2).loopStarted());
    }

    @Test
    void pruneDropsEveryChargeWhoseEntityIsNoLongerLoaded() {
        ChargeTracker t = new ChargeTracker();
        t.begin(1, FISTS);
        t.begin(2, FISTS);
        t.begin(3, FISTS);
        assertEquals(2, t.prune(List.of(2, 99)));
        assertNull(t.get(1));
        assertNotNull(t.get(2));
        assertNull(t.get(3));
        assertEquals(1, t.size());
    }

    @Test
    void pruneWithNobodyLoadedEmptiesTheTracker() {
        ChargeTracker t = new ChargeTracker();
        t.begin(1, FISTS);
        t.begin(2, FISTS);
        assertEquals(2, t.prune(Set.of()));
        assertEquals(0, t.size());
    }

    @Test
    void pruneKeepsAllLoadedChargesAndStateIntact() {
        ChargeTracker t = new ChargeTracker();
        ChargeTracker.State s = t.begin(1, FISTS);
        s.markLoopStarted();
        s.tickHeld();
        assertEquals(0, t.prune(List.of(1, 2)));
        assertSame(s, t.get(1));
        assertTrue(s.loopStarted());
        assertEquals(1, s.heldTicks());
    }

    @Test
    void clearForgetsEverything() {
        ChargeTracker t = new ChargeTracker();
        t.begin(1, FISTS);
        t.clear();
        assertEquals(0, t.size());
    }
}
