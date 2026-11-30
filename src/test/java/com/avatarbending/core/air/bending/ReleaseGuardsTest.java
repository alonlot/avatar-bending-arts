package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ReleaseGuardsTest {
    private static final String F = "avatarbending:air_shield";
    private static final String G = "avatarbending:tornado";

    @Test
    void anArmedGuardRefusesOneReleaseOfItsFamilyOnly() {
        ReleaseGuards g = new ReleaseGuards();
        g.arm(F, 100, 100, 50);
        assertTrue(g.active(F, 101));
        assertFalse(g.active(G, 101), "another family is never guarded");
        assertTrue(g.consume(F, 110), "the press's own release is refused");
        assertFalse(g.active(F, 111), "consumed: the next press casts normally");
        assertFalse(g.consume(F, 111));
    }

    @Test
    void anUnconsumedGuardExpires() {
        ReleaseGuards g = new ReleaseGuards();
        g.arm(F, 100, 100, 50);
        assertTrue(g.active(F, 149));
        assertFalse(g.active(F, 150), "the guard lasts exactly its ticks");
        assertFalse(g.consume(F, 150));
        assertTrue(g.isEmpty(), "an expired guard is dropped when looked at");
    }

    @Test
    void holdingThePressThatEndedTheChannelKeepsTheGuardUp() {
        ReleaseGuards g = new ReleaseGuards();
        g.arm(F, 100, 100, 50);
        for (int t = 101; t <= 400; t++) g.hold(F, 100, t, 50); // a 15-second hold of the same press
        assertTrue(g.active(F, 420), "still held a moment ago: its release must not recast");
        g.hold(F, 999, 401, 50);                                // a different press does not extend it
        g.hold(G, 100, 401, 50);                                // nor a press of another family
        assertFalse(g.active(F, 450));
    }

    @Test
    void rearmingReplacesAndClearDropsEverything() {
        ReleaseGuards g = new ReleaseGuards();
        g.arm(F, 100, 100, 5);
        g.arm(F, 120, 120, 50);
        assertTrue(g.active(F, 160));
        g.arm(G, 120, 120, 50);
        g.clear();
        assertFalse(g.active(F, 121));
        assertFalse(g.active(G, 121));
        assertTrue(g.isEmpty());
    }

    @Test
    void nonsenseInputsAreSafe() {
        ReleaseGuards g = new ReleaseGuards();
        g.arm(null, 1, 1, 50);
        g.arm(F, 1, 1, 0);
        assertTrue(g.isEmpty(), "a null family or a zero-length guard arms nothing");
        assertFalse(g.active(null, 1));
        assertFalse(g.consume(null, 1));
        g.hold(null, 1, 1, 50);
    }
}
