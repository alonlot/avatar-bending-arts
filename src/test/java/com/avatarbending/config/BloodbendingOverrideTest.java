package com.avatarbending.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** BloodbendingSwitch and WaterConfig share ONE in-memory override of {@code bloodbending.enabled}. */
class BloodbendingOverrideTest {
    @Test
    void overrideThroughSwitchIsSeenByWaterConfigAndRestored() {
        boolean base = WaterConfig.bloodbendingEnabled();
        Boolean prev = BloodbendingSwitch.overrideForTests(!base);
        try {
            assertNull(prev);
            assertEquals(!base, WaterConfig.bloodbendingEnabled());
            assertEquals(!base, BloodbendingSwitch.enabled());
        } finally {
            BloodbendingSwitch.overrideForTests(prev);
        }
        assertEquals(base, WaterConfig.bloodbendingEnabled());
        assertEquals(base, BloodbendingSwitch.enabled());
    }

    @Test
    void overrideThroughWaterConfigIsSeenByTheSwitchAndRestored() {
        boolean base = WaterConfig.bloodbendingEnabled();
        Boolean prev = WaterConfig.overrideBloodbendingEnabled(!base);
        try {
            assertNull(prev);
            assertEquals(!base, BloodbendingSwitch.enabled());
            assertEquals(!base, WaterConfig.bloodbendingEnabled());
        } finally {
            WaterConfig.overrideBloodbendingEnabled(prev);
        }
        assertEquals(base, BloodbendingSwitch.enabled());
    }

    @Test
    void nestedOverridesRestoreThePreviousValue() {
        Boolean outer = BloodbendingSwitch.overrideForTests(true);
        try {
            Boolean inner = WaterConfig.overrideBloodbendingEnabled(false);
            assertEquals(Boolean.TRUE, inner);
            assertEquals(false, BloodbendingSwitch.enabled());
            BloodbendingSwitch.overrideForTests(inner);
            assertEquals(true, WaterConfig.bloodbendingEnabled());
        } finally {
            BloodbendingSwitch.overrideForTests(outer);
        }
        assertNull(WaterConfig.overrideBloodbendingEnabled(null));
    }
}
