package com.avatarbending.core.air.temple;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class TempleRulesTest {
    // ---- anointing ------------------------------------------------------------------------
    @Test
    void anointingNeedsThirtySixOrTheInvention() {
        assertEquals(AnointingRules.Refusal.NOT_READY,
                AnointingRules.check(true, false, false, 35, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NONE,
                AnointingRules.check(true, false, false, 36, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NONE,
                AnointingRules.check(true, false, false, 30, true, true, 2, 2, 1));
    }

    @Test
    void barredAndRobelessAndBareHallsAreRefused() {
        assertEquals(AnointingRules.Refusal.BARRED,
                AnointingRules.check(true, true, false, 36, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NO_ROBE,
                AnointingRules.check(true, false, false, 36, false, false, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NO_INCENSE,
                AnointingRules.check(true, false, false, 36, false, true, 0, 2, 1));
        assertEquals(AnointingRules.Refusal.NO_BANNER,
                AnointingRules.check(true, false, false, 36, false, true, 1, 0, 1));
        assertEquals(AnointingRules.Refusal.NO_CHIMES,
                AnointingRules.check(true, false, false, 36, false, true, 1, 1, 0));
        assertEquals(AnointingRules.Refusal.ALREADY_ANOINTED,
                AnointingRules.check(true, false, true, 36, false, true, 2, 2, 1));
        assertEquals(AnointingRules.Refusal.NOT_AIRBENDER,
                AnointingRules.check(false, false, false, 36, false, true, 2, 2, 1));
    }

    // ---- doors ----------------------------------------------------------------------------
    @Test
    void doorTiers() {
        assertEquals(DoorRules.Refusal.NONE, DoorRules.bend(false, true, MasteryTier.NOVICE, false));
        assertEquals(DoorRules.Refusal.NOT_AIRBENDER, DoorRules.bend(false, false, MasteryTier.MASTER, false));
        assertEquals(DoorRules.Refusal.NOT_MASTER, DoorRules.bend(true, true, MasteryTier.ADEPT, false));
        assertEquals(DoorRules.Refusal.NONE, DoorRules.bend(true, true, MasteryTier.MASTER, false));
        assertEquals(DoorRules.Refusal.BARRED, DoorRules.bend(true, true, MasteryTier.MASTER, true),
                "barred: sanctuary doors stay shut (spec 8)");
        assertEquals(DoorRules.Refusal.BARRED, DoorRules.mechanism(true, true));
        assertEquals(DoorRules.Refusal.NONE, DoorRules.mechanism(true, false));
    }

    @Test
    void sustainedBlastChargesThenDecays() {
        float c = 0f;
        c = DoorRules.charge(c, 1f);
        c = DoorRules.charge(c, 1f);
        assertTrue(c < DoorRules.OPEN_AT, "two full pushes are not enough");
        c = DoorRules.charge(c, 1f);
        assertTrue(c >= DoorRules.OPEN_AT, "three are");
        assertTrue(DoorRules.decay(0.5f) < 0.5f);
        assertEquals(0f, DoorRules.charge(0f, Float.NaN), "NaN power must not charge");
    }

    @Test
    void bellowsNeedFourDistinctPumpsInsideTheWindow() {
        Map<Long, Long> pumps = new HashMap<>();
        pumps.put(1L, 100L); pumps.put(2L, 120L); pumps.put(3L, 150L);
        assertFalse(DoorRules.bellowsComplete(pumps, 160));
        pumps.put(4L, 20L); // too old
        assertFalse(DoorRules.bellowsComplete(pumps, 160));
        pumps.put(4L, 159L);
        assertTrue(DoorRules.bellowsComplete(pumps, 160));
    }

    // ---- sand painting --------------------------------------------------------------------
    @Test
    void sandPaintingIsImpermanent() {
        SandPaintingGrid g = new SandPaintingGrid();
        assertTrue(g.paint(3, 3, 4, 0L));
        assertEquals(4, g.colorAt(3, 3));
        assertEquals(4, g.colorAt(4, 4), "2x2 brush");
        assertFalse(g.fade(SandPaintingGrid.FADE_TICKS - 1));
        assertTrue(g.fade(SandPaintingGrid.FADE_TICKS + 1), "a day later it has faded");
        assertEquals(0, g.paintedCells());
        g.paint(0, 0, 1, 0L);
        assertTrue(g.blowAway());
        assertEquals(-1, g.colorAt(0, 0));
        assertFalse(g.paint(99, 99, 1, 0L), "out-of-range brush is ignored");
        assertFalse(g.paint(1, 1, 16, 0L), "dye ids are 0..15");
    }
}
