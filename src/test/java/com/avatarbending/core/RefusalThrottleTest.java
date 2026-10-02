package com.avatarbending.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RefusalThrottleTest {
    @Test
    void theFirstMessageAlwaysGoesThrough() {
        RefusalThrottle t = new RefusalThrottle();
        assertFalse(t.hasAcquired());
        assertTrue(t.tryAcquire(0));
        assertTrue(t.hasAcquired());
    }

    @Test
    void messagesInsideTheWindowAreSwallowedAndTheWindowDoesNotSlide() {
        RefusalThrottle t = new RefusalThrottle();
        assertTrue(t.tryAcquire(100));
        for (int tick = 101; tick < 100 + RefusalThrottle.MIN_INTERVAL_TICKS; tick++) {
            assertFalse(t.tryAcquire(tick), "tick " + tick);
        }
        // swallowed attempts did not extend the window: exactly 10 ticks after the shown one it opens
        assertTrue(t.tryAcquire(100 + RefusalThrottle.MIN_INTERVAL_TICKS));
    }

    @Test
    void holdingTheKeyEveryTickShowsAtMostOnePerWindow() {
        RefusalThrottle t = new RefusalThrottle();
        int shown = 0;
        for (int tick = 0; tick < 100; tick++) if (t.tryAcquire(tick)) shown++;
        assertTrue(shown == 10, "100 ticks of mashing: one message per 10 ticks, got " + shown);
    }

    @Test
    void aClockThatRestartedDoesNotMuteThePlayerForever() {
        RefusalThrottle t = new RefusalThrottle();
        assertTrue(t.tryAcquire(5000));
        assertTrue(t.tryAcquire(3), "tick counter went backwards (new server run)");
        assertFalse(t.tryAcquire(4));
    }
}
