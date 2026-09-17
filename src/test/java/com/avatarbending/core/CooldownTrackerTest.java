package com.avatarbending.core;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CooldownTrackerTest {
    @Test
    void unknownAbilityIsReady() {
        assertTrue(new CooldownTracker().isReady("avatarbending:fire_fists"));
    }

    @Test
    void settingACooldownBlocksUntilItExpires() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 3);
        assertFalse(cd.isReady("a"));
        cd.tick();
        cd.tick();
        assertFalse(cd.isReady("a"));
        cd.tick();
        assertTrue(cd.isReady("a"));
    }

    @Test
    void cooldownsAreIndependent() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 5);
        cd.set("b", 1);
        cd.tick();
        assertFalse(cd.isReady("a"));
        assertTrue(cd.isReady("b"));
    }

    @Test
    void remainingCountsDownAndFloorsAtZero() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 2);
        assertEquals(2, cd.remaining("a"));
        cd.tick();
        assertEquals(1, cd.remaining("a"));
        cd.tick();
        cd.tick();
        assertEquals(0, cd.remaining("a"));
    }

    @Test
    void expiredEntriesAreDroppedSoTheMapDoesNotGrow() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 1);
        cd.tick();
        assertTrue(cd.snapshot().isEmpty());
    }

    @Test
    void snapshotRestoreRoundTrips() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 7);
        Map<String, Integer> snap = cd.snapshot();
        CooldownTracker other = new CooldownTracker();
        other.restore(snap);
        assertEquals(7, other.remaining("a"));
    }

    @Test
    void settingZeroOrNegativeLeavesAbilityReady() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 0);
        assertTrue(cd.isReady("a"));
    }

    @Test
    void clearEmptiesTheTracker() {
        CooldownTracker cd = new CooldownTracker();
        cd.set("a", 5);
        cd.set("b", 3);
        cd.clear();
        assertTrue(cd.isReady("a"));
        assertTrue(cd.isReady("b"));
        assertTrue(cd.snapshot().isEmpty());
    }
}
