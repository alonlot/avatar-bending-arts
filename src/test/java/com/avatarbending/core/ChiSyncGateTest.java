package com.avatarbending.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChiSyncGateTest {
    @Test
    void theFullSnapshotGoesOutEveryTwentyTicksChangedOrNot() {
        assertTrue(ChiSyncGate.shouldSync(20, 50f, 50f));
        assertTrue(ChiSyncGate.shouldSync(40, 50f, 50f));
        assertTrue(ChiSyncGate.shouldSync(0, 50f, Float.NaN));
    }

    @Test
    void inBetweenItSyncsEveryTenTicksOnlyWhenChiChanged() {
        assertTrue(ChiSyncGate.shouldSync(10, 51f, 50f));
        assertTrue(ChiSyncGate.shouldSync(30, 49f, 50f));
        assertFalse(ChiSyncGate.shouldSync(10, 50f, 50f), "unchanged chi costs no packet");
    }

    @Test
    void neverOnOtherTicks() {
        for (int tick = 1; tick < 20; tick++) {
            if (tick == 10) continue;
            assertFalse(ChiSyncGate.shouldSync(tick, 51f, 50f), "tick " + tick);
        }
    }

    @Test
    void aRegeneratingPlayerGetsTwoSyncsPerSecondAndAFullOneNone() {
        int syncs = 0;
        float chi = 10f, last = Float.NaN;
        for (int tick = 1; tick <= 40; tick++) {
            chi += 0.25f;
            if (ChiSyncGate.shouldSync(tick, chi, last)) { syncs++; last = chi; }
        }
        assertTrue(syncs == 4, "40 ticks regenerating: syncs at 10, 20, 30, 40, got " + syncs);
        int idle = 0;
        for (int tick = 41; tick < 60; tick++) {
            if (ChiSyncGate.shouldSync(tick, chi, last)) { idle++; last = chi; }
        }
        assertTrue(idle == 0, "unchanged chi, ticks 41..59: no packet before the 60th tick's full sync, got " + idle);
    }
}
