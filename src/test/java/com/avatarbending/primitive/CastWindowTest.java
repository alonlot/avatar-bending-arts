package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** m1: the cast window that decides which player-emitter specs may be a cast start. */
class CastWindowTest {

    @Test
    void aCasterIsInsideTheWindowOnlyBetweenOpenAndClose() {
        CastWindow<String> w = new CastWindow<>();
        assertFalse(w.isOpen("a"), "a later tick, with no cast running, is outside the window");
        w.open("a");
        assertTrue(w.isOpen("a"));
        w.close("a");
        assertFalse(w.isOpen("a"), "once execute has returned, a channelled pulse is not a cast start");
    }

    @Test
    void castersAreIndependent() {
        CastWindow<String> w = new CastWindow<>();
        w.open("a");
        assertFalse(w.isOpen("b"));
        w.open("b");
        w.close("a");
        assertTrue(w.isOpen("b"));
        assertFalse(w.isOpen("a"));
    }

    @Test
    void aNestedCastKeepsTheWindowOpenUntilBothFinish() {
        CastWindow<String> w = new CastWindow<>();
        w.open("a");
        w.open("a");
        w.close("a");
        assertTrue(w.isOpen("a"), "the outer cast is still executing");
        w.close("a");
        assertFalse(w.isOpen("a"));
    }

    @Test
    void closingACasterThatIsNotOpenDoesNothing() {
        CastWindow<String> w = new CastWindow<>();
        w.close("a");
        assertFalse(w.isOpen("a"));
        w.open("a");
        assertTrue(w.isOpen("a"), "a stray close must not leave a negative depth that swallows the next open");
    }
}
