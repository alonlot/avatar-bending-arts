package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MudBlobShapeTest {
    @Test
    void theBlobIsRoundNotACube() {
        double[][] body = MudBlobShape.body();
        double topWidth = 0, midWidth = 0;
        for (double[] b : body) {
            if (b[1] > 0.35) topWidth = Math.max(topWidth, b[3]);
            if (Math.abs(b[1]) < 0.01) midWidth = Math.max(midWidth, b[3]);
        }
        assertTrue(topWidth < 0.5 * midWidth, "narrow at the poles: " + topWidth + " vs " + midWidth);
        assertTrue(body.length >= 5, "several stacked boxes");
    }

    @Test
    void everyBoxStaysInsideTheUnitCube() {
        for (double[][] set : new double[][][]{MudBlobShape.body(), MudBlobShape.gloss()}) {
            for (double[] b : set) {
                for (int axis = 0; axis < 3; axis++) {
                    assertTrue(Math.abs(b[axis]) + b[3 + axis] / 2 <= 0.5 + 1e-9, "box out of the cube on axis " + axis);
                }
            }
        }
    }

    @Test
    void wobbleStaysSmall() {
        for (int t = 0; t < 200; t++) for (int a = 0; a < 3; a++) {
            double w = MudBlobShape.wobble(t, a);
            assertTrue(w > 0.9 && w < 1.1);
        }
    }

    @Test
    void returnedArraysAreCopies() {
        MudBlobShape.body()[0][0] = 99;
        assertEquals(0, MudBlobShape.body()[0][0]);
    }
}
