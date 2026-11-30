package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.BadgermoleCavernGeometry.*;
import static org.junit.jupiter.api.Assertions.*;

class BadgermoleCavernGeometryTest {

    /**
     * Hollow den cells per dy (0..19) over dx, dz in -20..20, computed by the generator's own
     * {@code den_hollow} (python3 -c "import generate_badgermole_cavern as g; ..." from
     * build_scripts/earth). If the script's den changes, these numbers change: re-mirror.
     */
    private static final int[] PYTHON_HOLLOW_PER_DY =
            {0, 225, 225, 225, 225, 221, 221, 292, 383, 474, 531, 551, 528, 485, 410, 296, 170, 63, 0, 0};

    @Test
    void theChamberMatchesTheGeneratorCellForCell() {
        for (int dy = 0; dy < PYTHON_HOLLOW_PER_DY.length; dy++) {
            int n = 0;
            for (int dx = -20; dx <= 20; dx++) {
                for (int dz = -20; dz <= 20; dz++) {
                    if (inChamber(dx, dy, dz)) n++;
                }
            }
            assertEquals(PYTHON_HOLLOW_PER_DY[dy], n, "hollow cells at dy " + dy);
        }
        // spot cells checked against den_hollow, including jittered flare edges
        assertTrue(inChamber(10, 10, 3));
        assertFalse(inChamber(13, 11, 0));
        assertFalse(inChamber(-12, 9, 5));
        assertTrue(inChamber(9, 7, -3));
        assertFalse(inChamber(8, 6, 0), "dy 6 never opens over the maze ring");
        assertFalse(inChamber(7, 6, 7), "rounded corner");
        assertTrue(inChamber(6, 6, 6));
        assertTrue(inChamber(0, 17, 4));
        assertFalse(inChamber(0, 17, 5));
        assertFalse(inChamber(0, 0, 0), "the floor is not the chamber");
    }

    @Test
    void noiseIsBitExactWithThePythonHash() {
        assertEquals(0.08581673914702068, noise(-3, 5, 7, 91), 1e-15);
        assertEquals(0.5774319066147859, noise(123, -45, 6, 91), 1e-15);
        assertEquals(0.540383001449607, noise(-100, -100, -100, 7), 1e-15);
    }

    @Test
    void padsAreOnTheChamberFloorAndDistinct() {
        assertEquals(8, PADS.length);
        for (int i = 0; i < PADS.length; i++) {
            assertTrue(inChamber(PADS[i][0], 1, PADS[i][1]), "pad " + i + " under the den");
            assertEquals(i, padIndex(PADS[i][0], PADS[i][1]));
        }
        assertEquals(-1, padIndex(0, 0), "the controller is not a pad");
    }

    @Test
    void theMazeRingSurroundsTheChamberAndNeverOverlapsIt() {
        assertEquals(33, MAZE_SIZE);
        assertEquals(-(MAZE_SIZE / 2), MAZE_ORIGIN[0]);
        assertEquals(-(MAZE_SIZE / 2), MAZE_ORIGIN[2]);
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                for (int dy = 1; dy <= 4; dy++) {
                    assertFalse(inMaze(dx, dy, dz) && inChamber(dx, dy, dz), dx + "," + dy + "," + dz);
                    assertTrue(inMaze(dx, dy, dz) || inChamber(dx, dy, dz), "every maze-box cell is one or the other");
                }
            }
        }
        assertTrue(inMaze(-12, 1, 12));
        assertFalse(inMaze(-12, 5, 12), "above the corridors");
        assertFalse(inMaze(17, 1, 0), "the threshold line is outside the template");
    }

    @Test
    void theDarkZoneEndsAtTheThreshold() {
        assertEquals(17, THRESHOLD_DX);
        assertTrue(inCavern(THRESHOLD_DX, 1, 0));
        assertFalse(inCavern(THRESHOLD_DX + 1, 1, 0), "the gallery is lit by nothing but is outside");
        assertTrue(inCavern(0, CHAMBER_TOP, 0), "the vault is dark too");
        assertTrue(inCavern(-16, 1, -16));
        assertFalse(inCavern(-17, 1, 0));
        assertFalse(inCavern(0, -1, 0));
        for (int dy = 1; dy <= CHAMBER_TOP; dy++) {
            for (int dx = -20; dx <= 20; dx++) {
                for (int dz = -20; dz <= 20; dz++) {
                    if (inChamber(dx, dy, dz)) assertTrue(inCavern(dx, dy, dz), "the whole den is in the dark zone");
                }
            }
        }
    }

    @Test
    void layoutsCycleAndTheIntervalIsThreeDays() {
        assertArrayEquals(new String[]{"earth/badgermole_maze_a", "earth/badgermole_maze_b", "earth/badgermole_maze_c"},
                LAYOUT_NAMES);
        assertEquals(1, nextLayout(0));
        assertEquals(2, nextLayout(1));
        assertEquals(0, nextLayout(2));
        assertEquals(72000L, RESTAMP_INTERVAL_TICKS);
    }

    @Test
    void residentsHaveRoomInTheChamber() {
        assertEquals(2, MOLE_SPAWNS.length);
        for (int[] s : MOLE_SPAWNS) assertTrue(inChamber(s[0], s[1], s[2]));
    }
}
