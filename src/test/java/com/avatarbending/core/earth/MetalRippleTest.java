package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class MetalRippleTest {
    private static MetalRipple.Cells line(int fromZ, int toZ, int... gaps) {
        Set<Integer> holes = new HashSet<>();
        for (int g : gaps) holes.add(g);
        return (x, y, z) -> x == 0 && y == 0 && z >= fromZ && z <= toZ && !holes.contains(z);
    }

    @Test
    void theRippleRacesAlongAnUnbrokenLine() {
        List<int[]> path = MetalRipple.path(new int[]{0, 0, 0}, new int[]{0, 1, 8}, line(0, 8), MetalRipple.MAX_NODES);
        assertFalse(path.isEmpty());
        assertArrayEquals(new int[]{0, 0, 0}, path.get(0));
        int[] last = path.get(path.size() - 1);
        assertTrue(Math.abs(last[2] - 8) <= 1, "it ends under or beside the target");
        assertEquals(path.size() - 1, Math.abs(last[2]), "shortest path, one cell per step");
    }

    @Test
    void theRippleEndMustBeUnderOrBesideTheTarget() {
        int[] end = {0, 0, 8};
        assertTrue(MetalRipple.arrived(end, new int[]{0, 1, 8}), "on top of the end");
        assertTrue(MetalRipple.arrived(end, new int[]{1, 0, 9}), "diagonally beside the end");
        assertFalse(MetalRipple.arrived(end, new int[]{2, 1, 8}), "two blocks aside the target has left the ripple");
        assertFalse(MetalRipple.arrived(end, new int[]{0, 3, 8}), "and one that is lifted well clear of it");
    }

    @Test
    void aGapBreaksTheRipple() {
        assertTrue(MetalRipple.path(new int[]{0, 0, 0}, new int[]{0, 1, 8}, line(0, 8, 4), MetalRipple.MAX_NODES).isEmpty());
    }

    @Test
    void theSearchIsBounded() {
        MetalRipple.Cells everything = (x, y, z) -> y == 0;
        assertTrue(MetalRipple.path(new int[]{0, 0, 0}, new int[]{0, 1, 500}, everything, MetalRipple.MAX_NODES).isEmpty());
    }

    @Test
    void theStartMustBeMetal() {
        assertTrue(MetalRipple.path(new int[]{5, 5, 5}, new int[]{0, 1, 3}, line(0, 8), MetalRipple.MAX_NODES).isEmpty());
    }

    @Test
    void negativeCoordinatesRoundTrip() {
        MetalRipple.Cells neg = (x, y, z) -> x == -3 && y == -2 && z <= -1 && z >= -9;
        List<int[]> path = MetalRipple.path(new int[]{-3, -2, -1}, new int[]{-3, -1, -9}, neg, MetalRipple.MAX_NODES);
        assertEquals(8, path.size(), "it stops beside the goal");
        assertArrayEquals(new int[]{-3, -2, -1}, path.get(0));
        assertArrayEquals(new int[]{-3, -2, -8}, path.get(7));
    }
}
