package com.avatarbending.client.air;

import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class GliderFoldHoldTest {
    @Test
    void wingsStayOpenForAFewTicksAfterTheTagDrops() {
        Int2LongOpenHashMap seen = new Int2LongOpenHashMap();
        assertTrue(GliderFoldHold.showsOpen(seen, true, 7, 100));
        for (int dt = 1; dt <= GliderFoldHold.HOLD_TICKS; dt++) {
            assertTrue(GliderFoldHold.showsOpen(seen, false, 7, 100 + dt), "held at +" + dt);
        }
        assertFalse(GliderFoldHold.showsOpen(seen, false, 7, 100 + GliderFoldHold.HOLD_TICKS + 1));
        assertFalse(GliderFoldHold.showsOpen(seen, false, 7, 106), "and stays folded");
    }

    @Test
    void aStackThatWasNeverOpenStaysClosedAndEntitiesAreIndependent() {
        Int2LongOpenHashMap seen = new Int2LongOpenHashMap();
        assertFalse(GliderFoldHold.showsOpen(seen, false, 1, 50));
        assertTrue(GliderFoldHold.showsOpen(seen, true, 2, 50));
        assertFalse(GliderFoldHold.showsOpen(seen, false, 1, 51));
        assertTrue(GliderFoldHold.showsOpen(seen, false, 2, 51));
    }

    @Test
    void holdingIsReadOnlyAndFollowsTheSameWindow() {
        Int2LongOpenHashMap seen = new Int2LongOpenHashMap();
        assertFalse(GliderFoldHold.holding(seen, 3, 10), "never open: not holding");
        GliderFoldHold.showsOpen(seen, true, 3, 10);
        assertTrue(GliderFoldHold.holding(seen, 3, 10 + GliderFoldHold.HOLD_TICKS));
        assertFalse(GliderFoldHold.holding(seen, 3, 10 + GliderFoldHold.HOLD_TICKS + 1));
        assertTrue(seen.containsKey(3), "holding() never removes the entry");
    }
}
