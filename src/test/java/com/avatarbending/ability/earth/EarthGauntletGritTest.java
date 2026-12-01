package com.avatarbending.ability.earth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The charge grit stays below the elbow (clear of the face) and is thinner than before. */
class EarthGauntletGritTest {
    @Test
    void gritNeverRisesAboveTheElbow() {
        assertEquals(64.45, EarthGauntletVfx.belowElbow(64.0, 66.0), 1e-9);
        assertEquals(64.3, EarthGauntletVfx.belowElbow(64.0, 64.3), 1e-9);
    }

    @Test
    void gritCountIsHalfTheOldDensity() {
        for (float c = 0f; c <= 1f; c += 0.25f) {
            assertTrue(EarthGauntletVfx.gritCount(c) <= (3 + Math.round(3 * c)) / 2 + 1);
            assertTrue(EarthGauntletVfx.gritCount(c) >= 1);
        }
    }
}
