package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalCrumpleTest {
    @Test
    void riseProgressGrowsToTheCapAndIsClamped() {
        float a = MetalCrumple.riseProgress(0, 10, 0.7f);
        float b = MetalCrumple.riseProgress(5, 10, 0.7f);
        float c = MetalCrumple.riseProgress(9, 10, 0.7f);
        assertTrue(a < b && b < c, a + " " + b + " " + c);
        assertEquals(0.7f, c, 1e-6f);
        assertEquals(0.7f, MetalCrumple.riseProgress(50, 10, 0.7f), 1e-6f);
        assertEquals(0.7f, MetalCrumple.riseProgress(3, 0, 0.7f), 1e-6f);
    }

    @Test
    void flightKeepsTighteningToFullThenStays() {
        assertEquals(0.7f, MetalCrumple.flightProgress(0.7f, 0, 10), 1e-6f);
        assertTrue(MetalCrumple.flightProgress(0.7f, 5, 10) > 0.7f);
        assertEquals(1f, MetalCrumple.flightProgress(0.7f, 40, 10), 1e-6f);
        assertEquals(0f, MetalCrumple.clamp01(Float.NaN));
    }

    @Test
    void piecesAreDeterministicAndSpreadFurtherAsTheMetalCrumples() {
        float[] early = MetalCrumple.piece(2, 0.2f, 7);
        assertArrayEquals(early, MetalCrumple.piece(2, 0.2f, 7));
        float[] late = MetalCrumple.piece(2, 1f, 7);
        double offEarly = Math.abs(early[0]) + Math.abs(early[1]) + Math.abs(early[2]);
        double offLate = Math.abs(late[0]) + Math.abs(late[1]) + Math.abs(late[2]);
        assertTrue(offLate > offEarly);
        double tiltEarly = Math.abs(early[3]) + Math.abs(early[4]) + Math.abs(early[5]);
        double tiltLate = Math.abs(late[3]) + Math.abs(late[4]) + Math.abs(late[5]);
        assertTrue(tiltLate > tiltEarly);
    }

    @Test
    void theBallShrinksToAboutTwoThirdsAndPiecesAreSolid() {
        assertEquals(1f, MetalCrumple.overallScale(0f), 1e-6f);
        float full = MetalCrumple.overallScale(1f);
        assertTrue(full >= 0.6f && full <= 0.75f, "scale " + full);
        assertTrue(MetalCrumple.overallScale(0.5f) > full);
        assertTrue(MetalCrumple.PIECES <= 10);
        for (int seed = 0; seed < 40; seed++) {
            for (int i = 1; i < MetalCrumple.PIECES; i++) {
                float[] p = MetalCrumple.piece(i, 1f, seed);
                for (int k = 6; k < 9; k++) assertTrue(p[k] >= 0.24f, "plate too thin " + p[k]);
            }
        }
    }

    @Test
    void coreSquashesAndEveryPieceStaysSmallAndNearTheCentre() {
        assertTrue(MetalCrumple.piece(0, 1f, 3)[7] < MetalCrumple.piece(0, 0f, 3)[7]);
        for (int seed = -5; seed < 40; seed++) {
            for (int i = 0; i < MetalCrumple.PIECES; i++) {
                float[] p = MetalCrumple.piece(i, 1f, seed);
                for (int k = 0; k < 3; k++) assertTrue(Math.abs(p[k]) <= 0.5f, "offset " + p[k]);
                for (int k = 6; k < 9; k++) assertTrue(p[k] > 0.2f && p[k] <= 1f, "size " + p[k]);
            }
        }
    }
}
