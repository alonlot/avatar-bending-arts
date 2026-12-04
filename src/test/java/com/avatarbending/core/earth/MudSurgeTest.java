package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MudSurgeTest {
    @Test
    void onlyAJingFullReleaseShovesTheMud() {
        assertFalse(MudSurge.isSurge(1.0f));
        assertTrue(MudSurge.isSurge(JingMeter.FULL_RELEASE_MULTIPLIER));
        assertFalse(MudSurge.isSurge(Float.NaN));
    }

    @Test
    void speedIsAboutThreeBlocksASecond() {
        assertEquals(3.0, MudSurge.blocksPerSecond(), 1.0E-9);
    }

    @Test
    void rangeIsFourToEightBlocksAndTakesAboutThreeSeconds() {
        assertEquals(8.0, MudSurge.travelBlocks(12.0), 1.0E-9);
        assertEquals(4.0, MudSurge.travelBlocks(1.0), 1.0E-9);
        assertEquals(8.0, MudSurge.travelBlocks(Double.NaN), 1.0E-9);
        assertEquals(54, MudSurge.travelTicks(8.0));
        assertEquals(8.0, MudSurge.travelled(1000, 8.0), 1.0E-9);
        assertEquals(1.5, MudSurge.travelled(10, 8.0), 1.0E-9);
    }

    @Test
    void theWallIsThreeAcrossAndTwoHigh() {
        List<MudSurge.Cube> cubes = MudSurge.layout();
        assertEquals(MudSurge.WIDTH * MudSurge.HEIGHT, cubes.size());
        double left = 9, right = -9;
        for (MudSurge.Cube c : cubes) {
            left = Math.min(left, c.side() - c.size() / 2);
            right = Math.max(right, c.side() + c.size() / 2);
        }
        assertTrue(right - left >= 3.0 && right - left <= 3.6, "about 3 wide, got " + (right - left));
        assertTrue(MudSurge.wallTop() >= 1.9 && MudSurge.wallTop() <= 2.5, "about 2 high, got " + MudSurge.wallTop());
        assertTrue(cubes.get(1).forward() > cubes.get(0).forward(), "the middle column leads");
    }

    @Test
    void theMesaIsTwoBlocksHighAndEasesIn() {
        assertEquals(0.0, MudSurge.mesaHeight(0), 1.0E-9);
        assertEquals(2.0, MudSurge.mesaHeight(MudSurge.MESA_RISE_TICKS), 1.0E-9);
        assertEquals(2.0, MudSurge.mesaHeight(500), 1.0E-9);
        assertTrue(MudSurge.mesaHeight(3) > 2.0 * 3 / MudSurge.MESA_RISE_TICKS, "fast first, slow at the top");
    }

    @Test
    void theWallSlumpsAwayToNothing() {
        assertEquals(1.0, MudSurge.slumpScale(0), 1.0E-9);
        assertEquals(0.0, MudSurge.slumpScale(MudSurge.SLUMP_TICKS), 1.0E-9);
    }
}
