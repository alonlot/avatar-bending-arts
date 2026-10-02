package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PositionHistoryTest {

    @Test
    void keepsTheNewestPositionsOldestFirstAndIsBounded() {
        PositionHistory h = new PositionHistory(4);
        assertEquals(0, h.size());
        for (int i = 1; i <= 6; i++) h.push(i, 10 * i, 100 * i);
        assertEquals(4, h.size(), "never grows past its capacity");
        double[] out = new double[3];
        for (int k = 0; k < 4; k++) {
            h.get(k, out);
            assertArrayEquals(new double[] {3 + k, 10 * (3 + k), 100 * (3 + k)}, out, 0.0,
                    "index 0 is the oldest retained position");
        }
    }

    @Test
    void getRecentCountsFromTheNewestEnd() {
        PositionHistory h = new PositionHistory(8);
        for (int i = 0; i < 5; i++) h.push(i, 0, 0);
        double[] out = new double[3];
        h.getRecent(0, out);
        assertEquals(4, out[0], "0 ago is the newest");
        h.getRecent(4, out);
        assertEquals(0, out[0]);
    }

    @Test
    void clearEmptiesIt() {
        PositionHistory h = new PositionHistory(3);
        h.push(1, 2, 3);
        h.clear();
        assertEquals(0, h.size());
        assertThrows(IndexOutOfBoundsException.class, () -> h.get(0, new double[3]));
    }

    @Test
    void rejectsANonPositiveCapacity() {
        assertThrows(IllegalArgumentException.class, () -> new PositionHistory(0));
    }
}
