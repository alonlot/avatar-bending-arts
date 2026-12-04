package com.avatarbending.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashCountdownTest {

    @Test
    void aFlashLastsItsFullTicksAfterTheTickItStartedIn() {
        FlashCountdown f = new FlashCountdown();
        f.start(7, 2);
        assertTrue(f.active(7), "visible on the frames of the tick it was set in");
        f.tick(); // the tick that was already running
        assertTrue(f.active(7));
        f.tick();
        assertTrue(f.active(7), "second full tick");
        f.tick();
        assertFalse(f.active(7));
        assertTrue(f.isEmpty());
    }

    @Test
    void otherBodiesAreUnaffectedAndRestartExtends() {
        FlashCountdown f = new FlashCountdown();
        f.start(1, 3);
        assertFalse(f.active(2));
        f.tick();
        f.tick();
        f.start(1, 2);
        f.tick();
        f.tick();
        assertTrue(f.active(1));
        f.tick();
        assertFalse(f.active(1));
    }

    @Test
    void firstRenderIsReportedOncePerFlash() {
        FlashCountdown f = new FlashCountdown();
        assertFalse(f.firstRender(4));
        f.start(4, 2);
        assertTrue(f.firstRender(4));
        assertFalse(f.firstRender(4));
        f.clear();
        f.start(4, 2);
        assertTrue(f.firstRender(4));
    }

    @Test
    void zeroTicksNeverFlashes() {
        FlashCountdown f = new FlashCountdown();
        f.start(1, 0);
        assertFalse(f.active(1));
    }
}
