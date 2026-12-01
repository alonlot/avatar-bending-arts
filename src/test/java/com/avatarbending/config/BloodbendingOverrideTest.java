package com.avatarbending.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** WaterConfig holds the single in-memory override of {@code bloodbending.enabled}. */
class BloodbendingOverrideTest {
    @Test
    void overrideIsSeenAndRestored() {
        boolean base = WaterConfig.bloodbendingEnabled();
        Boolean prev = WaterConfig.overrideBloodbendingEnabled(!base);
        try {
            assertNull(prev);
            assertEquals(!base, WaterConfig.bloodbendingEnabled());
        } finally {
            WaterConfig.overrideBloodbendingEnabled(prev);
        }
        assertEquals(base, WaterConfig.bloodbendingEnabled());
    }

    @Test
    void nullClearsTheOverrideAndReturnsThePreviousOne() {
        boolean base = WaterConfig.bloodbendingEnabled();
        WaterConfig.overrideBloodbendingEnabled(!base);
        try {
            assertEquals(Boolean.valueOf(!base), WaterConfig.overrideBloodbendingEnabled(null));
            assertEquals(base, WaterConfig.bloodbendingEnabled());
            assertNull(WaterConfig.overrideBloodbendingEnabled(null));
        } finally {
            WaterConfig.overrideBloodbendingEnabled(null);
        }
    }

    @Test
    void nestedOverridesRestoreThePreviousValue() {
        Boolean outer = WaterConfig.overrideBloodbendingEnabled(true);
        try {
            Boolean inner = WaterConfig.overrideBloodbendingEnabled(false);
            assertEquals(Boolean.TRUE, inner);
            assertEquals(false, WaterConfig.bloodbendingEnabled());
            WaterConfig.overrideBloodbendingEnabled(inner);
            assertEquals(true, WaterConfig.bloodbendingEnabled());
        } finally {
            WaterConfig.overrideBloodbendingEnabled(outer);
        }
        assertNull(WaterConfig.overrideBloodbendingEnabled(null));
    }
}
