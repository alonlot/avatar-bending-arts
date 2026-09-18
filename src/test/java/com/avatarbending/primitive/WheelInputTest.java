package com.avatarbending.primitive;

import com.avatarbending.primitive.WheelInput.Action;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WheelInputTest {

    /** The reported bug: wheel just opened, releaseAll made isDown() false, R still held. */
    @Test
    void wheelStaysOpenWhileKeyPhysicallyHeldEvenThoughMappingReportsUp() {
        assertEquals(Action.NONE,
                WheelInput.decide(false, true, false, true, true, false, true));
    }

    @Test
    void wheelStaysOpenWhenPhysicalStateUnknownAndNoReleaseSeen() {
        assertEquals(Action.NONE,
                WheelInput.decide(false, true, false, false, false, false, true));
    }

    @Test
    void releaseEventConfirmsAndCloses() {
        assertEquals(Action.CONFIRM_AND_CLOSE,
                WheelInput.decide(false, true, false, true, true, true, true));
    }

    @Test
    void physicalReleaseWithoutEventConfirmsAndCloses() {
        assertEquals(Action.CONFIRM_AND_CLOSE,
                WheelInput.decide(false, true, false, true, false, false, true));
    }

    @Test
    void opensOnPressWithNoScreen() {
        assertEquals(Action.OPEN, WheelInput.decide(true, false, true, true, true, false, false));
    }

    @Test
    void neverOpensOverAnotherScreenSuchAsChat() {
        assertEquals(Action.NONE, WheelInput.decide(false, false, true, true, true, false, false));
    }

    @Test
    void doesNotReopenWhileLatched() {
        assertEquals(Action.NONE, WheelInput.decide(true, false, true, true, true, false, true));
    }

    @Test
    void escapeWhileHeldKeepsLatchEvenIfMappingWasReleasedByReleaseAll() {
        // Escape closed the wheel; releaseAll cleared the mapping but R is still held.
        boolean latch = WheelInput.nextLatch(true, false, false, true, true);
        assertTrue(latch);
        // A key-repeat event sets the mapping down again: must not reopen.
        assertEquals(Action.NONE, WheelInput.decide(true, false, true, true, true, false, latch));
    }

    @Test
    void latchClearsOnPhysicalReleaseAndNextPressOpens() {
        boolean latch = WheelInput.nextLatch(true, false, false, true, false);
        assertFalse(latch);
        assertEquals(Action.OPEN, WheelInput.decide(true, false, true, true, true, false, latch));
    }

    @Test
    void latchSetWhenOpened() {
        assertTrue(WheelInput.nextLatch(false, true, true, true, true));
    }

    @Test
    void latchFallsBackToMappingWhenPhysicalUnknown() {
        assertFalse(WheelInput.nextLatch(true, false, false, false, false));
        assertTrue(WheelInput.nextLatch(true, false, true, false, false));
    }
}
