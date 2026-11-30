package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.CoinLessonModel.*;
import static org.junit.jupiter.api.Assertions.*;

class CoinLessonModelTest {
    @Test
    void holdingFromADistanceForFiveSecondsMastersACoin() {
        int held = 0;
        for (int i = 0; i < HOLD_TICKS - 1; i++) {
            assertEquals(Outcome.HOLDING, tick(held, 5.0));
            held++;
        }
        assertEquals(Outcome.MASTERED, tick(held, 5.0), "the hundredth held tick");
    }

    @Test
    void closerThanTwoBlocksIsTouching() {
        assertEquals(Outcome.TOUCHED, tick(50, MIN_DISTANCE - 0.01));
        assertEquals(Outcome.TOUCHED, tick(HOLD_TICKS - 1, 0.0), "touching wins even on the last tick");
        assertEquals(Outcome.HOLDING, tick(0, MIN_DISTANCE));
    }

    @Test
    void holdDistanceIsClamped() {
        assertEquals(MIN_HOLD, holdDistance(1.0), 1e-9);
        assertEquals(5.5, holdDistance(5.5), 1e-9);
        assertEquals(MAX_HOLD, holdDistance(15.0), 1e-9);
    }

    @Test
    void threeCoinsCompleteTheLesson() {
        assertFalse(complete(COINS - 1));
        assertTrue(complete(COINS));
    }
}
