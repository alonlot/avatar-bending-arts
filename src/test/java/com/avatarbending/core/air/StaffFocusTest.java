package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.StaffFocus.*;
import static org.junit.jupiter.api.Assertions.*;

class StaffFocusTest {
    @Test
    void theStaffFocusesMostTheFansLessTheMechanistLeast() {
        for (Stat stat : Stat.values()) {
            assertEquals(1f, multiplier(Kind.NONE, stat), 1e-6f);
            assertTrue(multiplier(Kind.AIRBENDER_STAFF, stat) > multiplier(Kind.METAL_FANS, stat), stat.name());
            assertTrue(multiplier(Kind.METAL_FANS, stat) > multiplier(Kind.MECHANIST_GLIDER, stat), stat.name());
            assertTrue(multiplier(Kind.MECHANIST_GLIDER, stat) > 1f, "worse, not useless: " + stat.name());
        }
    }

    @Test
    void onlyStaffsGiveTheBladeForm() {
        assertTrue(isStaff(Kind.AIRBENDER_STAFF));
        assertTrue(isStaff(Kind.MECHANIST_GLIDER));
        assertFalse(isStaff(Kind.METAL_FANS));
        assertFalse(isStaff(Kind.NONE));
    }
}
