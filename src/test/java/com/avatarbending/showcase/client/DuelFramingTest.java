package com.avatarbending.showcase.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DuelFramingTest {

    @Test
    void closeFramingHoldsUntilTheFightersSpreadApart() {
        assertEquals(6.8, DuelFraming.distance(6.8, 6.0), 1e-9);
        assertEquals(0.62 * 12 + 2.5, DuelFraming.distance(6.8, 12.0), 1e-9);
        assertEquals(DuelFraming.distance(6.8, 12.0), DuelFraming.distance(6.8, -12.0), 1e-9);
    }

    @Test
    void approachIsRateLimited() {
        assertEquals(0.25, DuelFraming.approach(0.0, 5.0, 1.0), 1e-9);
        assertEquals(-0.5, DuelFraming.approach(0.0, -5.0, 2.0), 1e-9);
        assertEquals(1.0, DuelFraming.approach(0.9, 1.0, 1.0), 1e-9, "arrives instead of overshooting");
        assertEquals(3.0, DuelFraming.approach(3.0, 3.0, 4.0), 1e-9);
    }
}
