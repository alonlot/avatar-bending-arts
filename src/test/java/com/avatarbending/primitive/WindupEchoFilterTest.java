package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WindupEchoFilterTest {

    private static final String FISTS = "avatarbending:fire_fists";
    private static final String OTHER = "avatarbending:fire_whip";

    @Test
    void unpredictedEchoIsApplied() {
        WindupEchoFilter f = new WindupEchoFilter();
        assertFalse(f.consumeEcho(FISTS, 10));
    }

    @Test
    void predictedEchoIsIgnoredExactlyOnce() {
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, 10);
        assertTrue(f.consumeEcho(FISTS, 12), "the echo of our own windup must not restart the clip");
        assertFalse(f.consumeEcho(FISTS, 13), "one prediction swallows one echo");
    }

    @Test
    void echoForAnotherAbilityIsApplied() {
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, 10);
        assertFalse(f.consumeEcho(OTHER, 11));
        assertTrue(f.consumeEcho(FISTS, 11), "the unrelated echo must not consume the prediction");
    }

    @Test
    void fastDoubleTapSwallowsBothEchoes() {
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, 10);
        f.predicted(FISTS, 12); // second press before the first echo arrived
        assertTrue(f.consumeEcho(FISTS, 14));
        assertTrue(f.consumeEcho(FISTS, 16));
        assertFalse(f.consumeEcho(FISTS, 17));
    }

    @Test
    void predictionTheServerNeverEchoedExpires() {
        // The server refuses a begin it can't validate and sends no echo; that prediction must
        // not swallow a genuine echo much later.
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, 10);
        assertFalse(f.consumeEcho(FISTS, 10 + WindupEchoFilter.EXPIRY_TICKS + 1));
    }

    @Test
    void echoJustInsideTheWindowIsStillSwallowed() {
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, 10);
        assertTrue(f.consumeEcho(FISTS, 10 + WindupEchoFilter.EXPIRY_TICKS));
    }

    @Test
    void pendingPredictionsAreBounded() {
        WindupEchoFilter f = new WindupEchoFilter();
        for (int i = 0; i < 100; i++) f.predicted(FISTS, 10);
        int swallowed = 0;
        while (f.consumeEcho(FISTS, 11)) swallowed++;
        assertEquals(WindupEchoFilter.MAX_PENDING, swallowed);
    }

    @Test
    void resetForgetsEverything() {
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, 10);
        f.reset();
        assertFalse(f.consumeEcho(FISTS, 11));
    }

    @Test
    void clientTickCounterWrapIsHandled() {
        WindupEchoFilter f = new WindupEchoFilter();
        f.predicted(FISTS, Integer.MAX_VALUE - 1);
        assertTrue(f.consumeEcho(FISTS, Integer.MIN_VALUE + 1));
    }
}
