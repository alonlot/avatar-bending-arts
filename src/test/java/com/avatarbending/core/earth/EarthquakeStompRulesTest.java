package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 3B Task 9: the pure sizing rules of Earthquake Stomp. */
class EarthquakeStompRulesTest {

    @Test
    void aWarHammerAddsThreeBlocksOfReach() {
        assertEquals(5.0, EarthRules.stompRadius(false, 1f), 1e-9);
        assertEquals(8.0, EarthRules.stompRadius(true, 1f), 1e-9);
        assertTrue(EarthRules.stompRadius(false, 3f) > EarthRules.stompRadius(false, 1f), "full Jing widens the quake");
        assertEquals(5.0, EarthRules.stompRadius(false, 0.2f), 1e-9, "never below a plain release");
    }

    @Test
    void theFissureIsLongerWithAHammerAndNeverPastNineteen() {
        int plain = EarthRules.fissureLength(1f, 1f, false);
        assertEquals(EarthRules.fissureLength(1f, 1f), plain);
        assertEquals(plain + 3, EarthRules.fissureLength(1f, 1f, true));
        assertEquals(19, EarthRules.fissureLength(1f, 3f, true));
        assertTrue(EarthRules.fissureLength(0.35f, 1f, false) < plain, "a longer hold opens a longer fissure");
    }

    @Test
    void theBombBlastDoublesAtMostWithFullJing() {
        assertEquals(3f, EarthRules.bombRadius(1f), 1e-6);
        assertEquals(6f, EarthRules.bombRadius(3f), 1e-6);
        assertEquals(3f, EarthRules.bombRadius(Float.NaN), 1e-6);
    }
}
