package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ShelterShapeTest {

    private static Set<String> keys(List<int[]> cells) {
        Set<String> s = new HashSet<>();
        for (int[] c : cells) s.add(c[0] + "," + c[1] + "," + c[2]);
        return s;
    }

    @Test
    void theBenderFitsInsideStanding() {
        Set<String> shell = keys(ShelterShape.shell(2));
        assertFalse(shell.contains("0,0,0"), "feet cell must be open");
        assertFalse(shell.contains("0,1,0"), "head cell must be open");
        assertTrue(shell.contains("0,2,0"), "the roof is right above the head");
    }

    @Test
    void nothingIsBelowTheGround() {
        for (int[] c : ShelterShape.shell(2)) assertTrue(c[1] >= 0);
    }

    @Test
    void cellsAreOrderedBottomUp() {
        List<int[]> cells = ShelterShape.shell(2);
        for (int i = 1; i < cells.size(); i++) assertTrue(cells.get(i)[1] >= cells.get(i - 1)[1]);
    }

    @Test
    void theLayersPartitionTheShellBottomUp() {
        List<List<int[]>> layers = ShelterShape.layers(2);
        assertEquals(3, layers.size(), "a radius-2 dome closes in three rings: wall, shoulder, roof");
        int total = 0;
        for (int i = 0; i < layers.size(); i++) {
            for (int[] c : layers.get(i)) assertEquals(i, c[1], "layer " + i);
            total += layers.get(i).size();
        }
        assertEquals(ShelterShape.shell(2).size(), total);
    }

    @Test
    void aRadiusBelowOneIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> ShelterShape.shell(0));
    }

    @Test
    void theDomeIsClosed() {
        for (int r = 2; r <= 3; r++) {
            Set<String> shell = keys(ShelterShape.shell(r));
            Deque<int[]> open = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            open.add(new int[]{0, 0, 0});
            seen.add("0,0,0");
            int[][] steps = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
            while (!open.isEmpty()) {
                int[] c = open.poll();
                assertTrue(Math.abs(c[0]) <= r + 1 && Math.abs(c[2]) <= r + 1 && c[1] <= r + 1,
                        "r=" + r + ": air inside the dome leaks out at " + c[0] + "," + c[1] + "," + c[2]);
                for (int[] s : steps) {
                    int[] n = {c[0] + s[0], c[1] + s[1], c[2] + s[2]};
                    if (n[1] < 0) continue; // the ground
                    String k = n[0] + "," + n[1] + "," + n[2];
                    if (shell.contains(k) || !seen.add(k)) continue;
                    open.add(n);
                }
            }
        }
    }

    @Test
    void stairsFaceTheBenderAndCapAndGroundRingStayFull() {
        for (int r = 2; r <= 3; r++) {
            for (int[] c : ShelterShape.shell(r)) {
                int[] f = ShelterShape.stairFacing(c[0], c[1], c[2]);
                if (c[1] == 0 || (c[0] == 0 && c[2] == 0)) {
                    assertNull(f, "ground ring and cap are full blocks");
                    continue;
                }
                assertNotNull(f);
                assertEquals(1, Math.abs(f[0]) + Math.abs(f[1]), "a horizontal facing");
                assertTrue(f[0] * c[0] + f[1] * c[2] < 0, "high side toward the axis at " + c[0] + "," + c[1] + "," + c[2]);
            }
        }
        long stairs = ShelterShape.shell(2).stream().filter(c -> ShelterShape.stairFacing(c[0], c[1], c[2]) != null).count();
        assertEquals(16 + 8, stairs, "the dy=1 ring and the 8 roof edge cells are stairs");
    }

    @Test
    void stairMaterialReadsAsRubbleOfTheGround() {
        assertEquals("mud_brick_stairs", ShelterShape.stairPath("dirt"));
        assertEquals("mud_brick_stairs", ShelterShape.stairPath("grass_block"));
        assertEquals("cobblestone_stairs", ShelterShape.stairPath("stone"));
        assertEquals("sandstone_stairs", ShelterShape.stairPath("sand"));
        assertEquals("andesite_stairs", ShelterShape.stairPath("andesite"));
    }
}
