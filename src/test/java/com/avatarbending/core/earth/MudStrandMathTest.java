package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MudStrandMathTest {
    @Test
    void runsFromTheFootBackToTheGroundBehindTheMovement() {
        double[][] s = MudStrandMath.strand(1, 65.4, 2, 0, 0.1, 65.0, 5);
        assertEquals(5, s.length);
        assertArrayEquals(new double[]{1, 65.4, 2}, s[0], 1e-9);
        assertEquals(65.0, s[4][1], 1e-9, "anchored on the ground");
        assertTrue(s[4][2] < 2.0, "behind a creature walking +z");
        assertEquals(1.0, s[4][0], 1e-9);
    }

    @Test
    void neverDipsBelowTheGroundAndStretchIsBounded() {
        double[][] s = MudStrandMath.strand(0, 65.1, 0, 3, 0, 65.0, 8);
        for (double[] p : s) assertTrue(p[1] >= 65.0);
        assertTrue(Math.abs(s[7][0]) <= MudStrandMath.MAX_STRETCH + 1e-9);
    }

    @Test
    void standingStillDrawsNothing() {
        assertEquals(0, MudStrandMath.strand(0, 1, 0, 0, 0, 0, 5).length);
        assertEquals(0, MudStrandMath.strand(0, 1, 0, 1, 0, 0, 1).length);
    }
}
