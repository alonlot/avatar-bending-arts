package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** #3 Water Whip: reach and weight with the hold, the curved lash, the ice whip's haul, the kick. */
class WaterWhipRulesTest {
    @Test
    void holdingMakesALongerHeavierWhip() {
        assertEquals(WaterWhipRules.MIN_REACH, WaterWhipRules.reach(0f), 1e-9);
        assertEquals(WaterWhipRules.MAX_REACH, WaterWhipRules.reach(1f), 1e-9);
        assertTrue(WaterWhipRules.crackDamage(1f) > WaterWhipRules.crackDamage(0f));
        assertTrue(WaterWhipRules.knockback(1f) > WaterWhipRules.knockback(0f));
        assertTrue(WaterWhipRules.bodyDamage(0f) < WaterWhipRules.crackDamage(0f), "the crack is the hard part");
        assertEquals(WaterWhipRules.MIN_REACH, WaterWhipRules.reach(Float.NaN), 1e-9);
    }

    @Test
    void theLashIsACurveNotABeam() {
        double len = 8;
        assertEquals(0.0, WaterWhipRules.lateral(0, len), 1e-9, "leaves the palm");
        assertEquals(0.0, WaterWhipRules.lateral(1, len), 1e-9, "cracks on the aim line");
        double peak = 0;
        for (int i = 0; i <= 100; i++) peak = Math.max(peak, WaterWhipRules.lateral(i / 100.0, len));
        assertTrue(peak > 0.95 * WaterWhipRules.bow(len) && peak <= WaterWhipRules.bow(len) + 1e-9,
                "the belly bows out by the bow, peak " + peak);
        assertTrue(WaterWhipRules.lateral(0.3, len) > WaterWhipRules.lateral(0.7, len),
                "the belly trails toward the palm (the sweep)");
        assertTrue(WaterWhipRules.lift(0.5, len) > 0);
        assertEquals(0.0, WaterWhipRules.lift(0, len), 1e-9);
        assertEquals(0.0, WaterWhipRules.lift(1, len), 1e-9, "the crack is on the aim line");
    }

    @Test
    void onlyTheFarEndOfTheIceWhipFreezes() {
        assertFalse(WaterWhipRules.frozenAt(0.0));
        assertFalse(WaterWhipRules.frozenAt(0.5));
        assertTrue(WaterWhipRules.frozenAt(0.8));
        assertTrue(WaterWhipRules.frozenAt(1.0));
    }

    @Test
    void theFrozenEndHaulsTheTargetIn() {
        double[] v = WaterWhipRules.haul(0, 0, 7);
        assertTrue(v[2] < -0.4, "toward the bender, fast: " + v[2]);
        assertTrue(v[1] > 0, "lifted clear of the ground");
        assertEquals(0.0, v[0], 1e-9);
        double[] near = WaterWhipRules.haul(0, 0, 1);
        assertArrayEquals(new double[] {0, 0, 0}, near, 1e-9, "inside the slack: nothing to haul");
        assertTrue(-WaterWhipRules.haul(0, 0, 11)[2] > -v[2], "a far target is hauled harder");
    }

    @Test
    void theKickRunsTheWholeRange() {
        int n = WaterWhipRules.kickSamples();
        assertEquals(1.0, WaterWhipRules.kickDistance(0), 1e-9);
        assertEquals(WaterWhipRules.KICK_RANGE, WaterWhipRules.kickDistance(n - 1), 1e-9);
    }

    @Test
    void theFrozenEndGrowsInAndFlashesThenSettles() {
        assertEquals(0.0, WaterWhipRules.freezeGrow(0), 1e-9);
        assertEquals(1.0, WaterWhipRules.freezeGrow(WaterWhipRules.FREEZE_GROW_TICKS), 1e-9);
        assertEquals(1.0, WaterWhipRules.frostFlash(0), 1e-9);
        assertEquals(0.0, WaterWhipRules.frostFlash(WaterWhipRules.FROST_FLASH_TICKS), 1e-9);
        assertTrue(WaterWhipRules.FROZEN_ROPE_LENGTH >= 1.0 && WaterWhipRules.FROZEN_ROPE_LENGTH <= 2.0);
    }
}
