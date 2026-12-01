package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PebbleLifetimeTest {
    @Test
    void futureStampHasTimeLeft() {
        assertEquals(400, PebbleLifetime.remaining(1400, 1000));
        assertFalse(PebbleLifetime.expired(1400, 1000));
    }

    @Test
    void pastOrCurrentStampIsExpired() {
        assertTrue(PebbleLifetime.expired(1000, 1000));
        assertTrue(PebbleLifetime.expired(10, 1000));
        assertTrue(PebbleLifetime.remaining(10, 1000) <= 0);
    }

    @Test
    void absurdFutureStampIsTreatedAsExpired() {
        assertTrue(PebbleLifetime.expired(1000 + PebbleLifetime.MAX_TICKS + 1, 1000));
        assertFalse(PebbleLifetime.expired(1000 + PebbleLifetime.MAX_TICKS, 1000));
    }
}
