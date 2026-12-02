package com.avatarbending.core.earth;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class CompactBallShapeTest {
    @Test
    void bodyStaysInsideTheUnitCube() {
        for (double[] b : CompactBallShape.body()) {
            for (int a = 0; a < 3; a++) {
                assertTrue(Math.abs(b[a]) + b[a + 3] / 2.0 <= 0.5 + 1e-9, "box inside the unit cube");
            }
        }
    }

    @Test
    void bodyIsRoundedWiderInTheMiddle() {
        double[][] b = CompactBallShape.body();
        assertTrue(b[0][3] < b[2][3]);
        assertTrue(b[6][3] < b[2][3]);
    }

    @Test
    void squeezeShrinksToHalfAndRoundsMidway() {
        assertEquals(1.4f, CompactBallShape.scaleAt(0, 1.4f, 0.5f), 1e-6);
        assertEquals(0.5f, CompactBallShape.scaleAt(1, 1.4f, 0.5f), 1e-6);
        assertEquals(0.5f, CompactBallShape.scaleAt(3, 1.4f, 0.5f), 1e-6);
        assertFalse(CompactBallShape.rounded(0.3));
        assertTrue(CompactBallShape.rounded(0.5));
    }

    @Test
    void sandGoesDarker() {
        assertEquals("red_sandstone", CompactBallShape.darkPath("sand"));
        assertEquals("red_sandstone", CompactBallShape.darkPath("sandstone"));
        assertEquals("terracotta", CompactBallShape.darkPath("red_sand"));
        assertEquals("terracotta", CompactBallShape.darkPath("red_sandstone"));
        assertEquals("stone", CompactBallShape.darkPath("stone"));
    }
}
