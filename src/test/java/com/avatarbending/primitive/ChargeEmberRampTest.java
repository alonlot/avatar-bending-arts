package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChargeEmberRampTest {
    private static final int MAX = 30;

    @Test
    void noEmbersBeforeTheHoldHasStartedOrWithABadMax() {
        assertEquals(0, ChargeEmberRamp.count(0, MAX));
        assertEquals(0, ChargeEmberRamp.count(-5, MAX));
        assertEquals(0f, ChargeEmberRamp.progress(10, 0));
    }

    @Test
    void sparseAtFirstThenOnePerTickThenTwo() {
        assertEquals(0, ChargeEmberRamp.count(1, MAX));
        assertEquals(1, ChargeEmberRamp.count(2, MAX));
        assertEquals(1, ChargeEmberRamp.count(10, MAX));
        assertEquals(1, ChargeEmberRamp.count(19, MAX));
        assertEquals(2, ChargeEmberRamp.count(20, MAX));
        assertEquals(2, ChargeEmberRamp.count(MAX, MAX));
        assertEquals(2, ChargeEmberRamp.count(10_000, MAX), "a very long hold stays capped");
    }

    @Test
    void neverDecreasesAsTheHoldGetsLongerExceptTheEarlyAlternation() {
        for (int t = 10; t < 200; t++) {
            assertTrue(ChargeEmberRamp.count(t + 1, MAX) >= ChargeEmberRamp.count(t, MAX), "tick " + t);
        }
    }

    @Test
    void scaleGrowsWithChargeAndIsBounded() {
        assertTrue(ChargeEmberRamp.scale(MAX, MAX) > ChargeEmberRamp.scale(1, MAX));
        assertEquals(ChargeEmberRamp.scale(MAX, MAX), ChargeEmberRamp.scale(5 * MAX, MAX));
    }
}
