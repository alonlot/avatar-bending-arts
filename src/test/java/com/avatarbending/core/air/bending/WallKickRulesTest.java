package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WallKickRulesTest {
    @Test
    void aClingingRunnerKicksAfterOneBodyHeightWhenAWallFacesItWithinThreeBlocks() {
        assertTrue(WallKickRules.shouldKick(true, 1.8, 2.4));
        assertTrue(WallKickRules.shouldKick(true, 2.5, 0.2), "a narrow shaft");
        assertTrue(WallKickRules.shouldKick(true, 1.8, WallKickRules.MAX_GAP), "exactly three blocks");
    }

    @Test
    void noKickWithoutAClingTheHeightOrASecondWallWithinReach() {
        assertFalse(WallKickRules.shouldKick(false, 3.0, 1.0), "not clinging");
        assertFalse(WallKickRules.shouldKick(true, 1.79, 1.0), "not yet one body height");
        assertFalse(WallKickRules.shouldKick(true, 3.0, Double.NaN), "no wall behind: the plain single-wall climb");
        assertFalse(WallKickRules.shouldKick(true, 3.0, 3.01), "the facing wall is too far");
        assertFalse(WallKickRules.shouldKick(true, Double.NaN, 1.0));
        assertFalse(WallKickRules.shouldKick(true, 3.0, -1.0));
    }

    @Test
    void aKickFliesLongEnoughToCrossTheGapAndNotForever() {
        for (double gap = 0; gap <= WallKickRules.MAX_GAP; gap += 0.25) {
            int ticks = WallKickRules.flightTicks(gap);
            assertTrue(ticks * WallKickRules.KICK_SPEED >= gap, "crosses " + gap);
            assertTrue(ticks <= 12, "bounded: " + ticks);
        }
        assertEquals(WallKickRules.flightTicks(WallKickRules.MAX_GAP), WallKickRules.flightTicks(Double.NaN));
        assertEquals(1.8, WallKickRules.KICK_HEIGHT, 1e-9);
    }
}
