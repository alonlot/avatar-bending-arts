package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.BadgermoleCavernGeometry.*;
import static org.junit.jupiter.api.Assertions.*;

class BadgermoleCavernGeometryTest {
    @Test
    void padsAreInsideTheChamberDistinctAndSpacedForABadgermole() {
        assertEquals(8, PADS.length);
        for (int i = 0; i < PADS.length; i++) {
            assertTrue(inChamber(PADS[i][0], 1, PADS[i][1]), "pad " + i + " inside the chamber");
            assertEquals(i, padIndex(PADS[i][0], PADS[i][1]));
            for (int j = i + 1; j < PADS.length; j++) {
                double d = Math.hypot(PADS[i][0] - PADS[j][0], PADS[i][1] - PADS[j][1]);
                assertTrue(d >= 4.0, "pads " + i + "," + j + " at least 4 apart (a badgermole is 3.2 wide, G-11)");
            }
        }
        assertEquals(-1, padIndex(0, 0), "the controller is not a pad");
    }

    @Test
    void theChamberSitsInsideTheCavernAndCorridorsAreTheRest() {
        assertTrue(inChamber(0, 1, 0));
        assertTrue(inCavern(0, 1, 0));
        assertFalse(inCorridors(0, 1, 0));
        assertTrue(inCorridors(-12, 1, 12));
        assertTrue(inCavern(CAVERN_MAX_X, 1, 0), "the threshold corridor is dark too");
        assertFalse(inCavern(CAVERN_MAX_X + 1, 1, 0), "the shaft is outside the dark");
        assertFalse(inCavern(0, -1, 0));
    }

    @Test
    void theMazeGridClosesAroundTheChamber() {
        assertEquals(MAZE_CELLS * CELL_PITCH + 1, MAZE_SIZE);
        assertEquals(-(MAZE_SIZE / 2), MAZE_ORIGIN[0]);
        assertEquals(2 * CELL_PITCH + 1 - MAZE_SIZE / 2, -CHAMBER_HALF, "the chamber is the centre 4x4 cells");
    }

    @Test
    void corridorsAreWideEnoughForTheGiantBadgermole() {
        // G-11/G-12: the mole's box is 3.2 wide and 2.4 tall; a corridor is pitch - 1 wide
        assertTrue(CELL_PITCH - 1 >= 4, "corridors at least 4 wide");
        assertTrue(MAZE_HEIGHT >= 3, "corridors at least 3 tall");
    }

    @Test
    void layoutsCycleThroughAllThree() {
        assertEquals(3, LAYOUT_NAMES.length);
        assertEquals(1, nextLayout(0));
        assertEquals(2, nextLayout(1));
        assertEquals(0, nextLayout(2));
        assertEquals(72000L, RESTAMP_INTERVAL_TICKS, "P-8: every three in-game days");
    }

    @Test
    void residentsSpawnInsideTheChamber() {
        assertEquals(2, MOLE_SPAWNS.length, "two adult badgermoles live in it");
        for (int[] s : MOLE_SPAWNS) assertTrue(inChamber(s[0], s[1], s[2]));
    }
}
