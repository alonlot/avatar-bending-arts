package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Batch-2 review n1: the speed modifier is only rewritten when the bonus actually changed. */
class AirClothingHandlerTest {

    @Test
    void nothingIsWrittenWhenTheBonusIsUnchanged() {
        assertFalse(AirClothingHandler.needsWrite(null, 0f), "no clothes, no modifier: leave it");
        assertFalse(AirClothingHandler.needsWrite(0.10, 0.10f), "same bonus as applied: leave it");
    }

    @Test
    void aChangedBonusIsWritten() {
        assertTrue(AirClothingHandler.needsWrite(null, 0.10f), "put on: add");
        assertTrue(AirClothingHandler.needsWrite(0.10, 0f), "taken off: remove");
        assertTrue(AirClothingHandler.needsWrite(0.10, 0.0333f), "one piece taken off: rewrite");
    }
}
