package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TextCaseTest {
    @Test
    void capitalizesOnlyTheFirstLetter() {
        assertEquals("Short jet of fire along your aim", TextCase.capitalizeFirst("short jet of fire along your aim"));
        assertEquals("Already fine", TextCase.capitalizeFirst("Already fine"));
        assertEquals("  Spaced", TextCase.capitalizeFirst("  spaced"));
        assertEquals("1st thing", TextCase.capitalizeFirst("1st thing"));
        assertEquals("", TextCase.capitalizeFirst(""));
        assertEquals("", TextCase.capitalizeFirst(null));
        assertEquals("   ", TextCase.capitalizeFirst("   "));
    }
}
