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
    void thePrimaryLashArcsOverTheHead() {
        double peak = 0;
        for (int i = 0; i <= 100; i++) peak = Math.max(peak, WaterWhipRules.lift(i / 100.0, 6, true));
        assertEquals(2.1, WaterWhipRules.overheadPeak(6), 1e-9);
        assertTrue(peak >= 2.1 && peak < 2.1 + WaterWhipRules.bow(6), "hump of 0.35*len: " + peak);
        assertEquals(2.5, WaterWhipRules.overheadPeak(10), 1e-9, "capped at 2.5 blocks");
        assertEquals(0.0, WaterWhipRules.lift(0, 8, true), 1e-9);
        assertEquals(0.0, WaterWhipRules.lift(1, 8, true), 1e-9);
        assertTrue(WaterWhipRules.lift(0.4, 8, true) > 2.0 && WaterWhipRules.lift(0.9, 8, true) < 1.0, "drops onto the target");
        assertEquals(WaterWhipRules.lift(0.5, 8), WaterWhipRules.lift(0.5, 8, false), 1e-12, "other whips unchanged");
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

    @Test
    void theFullWhipIsTwinThickRopesTaperingToTheTip() {
        assertFalse(WaterWhipRules.isFull(0.3f));
        assertTrue(WaterWhipRules.isFull(WaterWhipRules.FULL_CHARGE));
        assertFalse(WaterWhipRules.isFull(Float.NaN));
        assertEquals(6, WaterWhipRules.TWIN_DELAY_TICKS, "0.3 s between the ropes");
        assertEquals(0.4, WaterWhipRules.ropeWidth(0, 1.0), 1e-9);
        assertEquals(0.15, WaterWhipRules.ropeWidth(1, 1.0), 1e-9);
        assertTrue(WaterWhipRules.ropeWidth(0.5, 1.0) < WaterWhipRules.ropeWidth(0.2, 1.0));
        double hump = 0, offHump = 0;
        for (int i = 0; i <= 100; i++) {
            hump = Math.max(hump, WaterWhipRules.lift(i / 100.0, 6, 1.0));
            offHump = Math.max(offHump, WaterWhipRules.lift(i / 100.0, 6, WaterWhipRules.OFF_HAND_HUMP));
        }
        assertTrue(offHump < hump, "the off hand's rope is the low one");
        assertEquals(0.0, WaterWhipRules.lift(1, 6, WaterWhipRules.OFF_HAND_HUMP), 1e-9);
    }

    @Test
    void aWideBodyABoatOrAMinecartIsHeavy() {
        assertTrue(WaterWhipRules.isHeavy(1.4, false), "iron golem width 1.4");
        assertTrue(WaterWhipRules.isHeavy((double) 1.4f, false), "the golem's float width");
        assertTrue(WaterWhipRules.isHeavy(1.95, false), "ravager");
        assertFalse(WaterWhipRules.isHeavy(0.6, false), "zombie");
        assertFalse(WaterWhipRules.isHeavy(Double.NaN, false));
        assertTrue(WaterWhipRules.isHeavy(0.98, true), "a minecart whatever its width");
    }

    @Test
    void theFlipTossesAnythingAboutOneAndAHalfBlocks() {
        for (double gravity : new double[] {WaterWhipRules.GRAVITY_LIVING, WaterWhipRules.GRAVITY_VEHICLE}) {
            double v0 = WaterWhipRules.liftVelocity(WaterWhipRules.FLIP_LIFT, gravity);
            assertEquals(WaterWhipRules.FLIP_LIFT, WaterWhipRules.riseOf(v0, gravity), 0.01, "gravity " + gravity);
        }
        assertTrue(WaterWhipRules.liftVelocity(1.5, 0.04) < WaterWhipRules.liftVelocity(1.5, 0.08), "a light fall needs less speed");
        assertEquals(180.0, WaterWhipRules.FLIP_ROLL_DEGREES, 1e-9, "half a roll");
    }

    @Test
    void theHooksTuckUnderTheTargetsEdges() {
        assertEquals(0.5, WaterWhipRules.hookOffset(1.4), 1e-9);
        assertTrue(WaterWhipRules.hookOffset(0.3) >= 0.2, "never inside each other");
        assertTrue(WaterWhipRules.hookOffset(1.95) < 1.95 * 0.5, "under, not outside, the body");
    }
}
