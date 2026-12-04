package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The geometry of the travelling flat sheets (Leg Forms' kick wave, Fire Blade's crescent). */
class FireSheetMathTest {

    private static final double[] AHEAD = {0, 0, 1};
    private static final double[] WAVE_GROW = FireSheetMath.inflation(AHEAD, FireSheetMath.WAVE_WIDTH, FireSheetMath.WAVE_HEIGHT);
    private static final double[] CRESCENT_GROW =
            FireSheetMath.inflation(AHEAD, FireSheetMath.CRESCENT_WIDTH, FireSheetMath.CRESCENT_HEIGHT);

    /** A 0.6 x 1.95 creature box standing on the floor at (x, 0, z). */
    private static double[][] husk(double x, double y, double z) {
        return new double[][] {{x - 0.3, y, z - 0.3}, {x + 0.3, y + 1.95, z + 0.3}};
    }

    @Test
    void theWaveIsAsWideAndAsHighAndAsFastAsTheShow() {
        assertEquals(3.0, FireSheetMath.WAVE_WIDTH);
        assertEquals(0.8, FireSheetMath.WAVE_HEIGHT);
        assertEquals(1.5, FireSheetMath.WAVE_SPEED, "12 blocks in 8 ticks (was 1.2, 10 ticks)");
        assertEquals(12.0, FireSheetMath.WAVE_RANGE);
        assertEquals(2.4, FireSheetMath.CRESCENT_WIDTH);
        assertEquals(2.6, FireSheetMath.CRESCENT_HEIGHT);
        assertEquals(8.0, FireSheetMath.CRESCENT_RANGE);
    }

    @Test
    void theWaveTravelsEightTicksAndIsOnScreenAboutASecond() {
        assertEquals(8, FireSheetMath.travelTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED));
        assertEquals(9, FireSheetMath.lifeTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED));
        int onScreen = FireSheetMath.onScreenTicks(FireSheetMath.WAVE_RANGE, FireSheetMath.WAVE_SPEED);
        assertTrue(onScreen >= 16 && onScreen <= 24, "about 1 s (20 ticks) with the tail, got " + onScreen);
        assertEquals(6, FireSheetMath.travelTicks(FireSheetMath.CRESCENT_RANGE, FireSheetMath.CRESCENT_SPEED));
    }

    @Test
    void distanceAfterIsLinearAndClampedToTheRange() {
        assertEquals(0.0, FireSheetMath.distanceAfter(0, 12, 1.2));
        assertEquals(0.0, FireSheetMath.distanceAfter(-3, 12, 1.2));
        assertEquals(6.0, FireSheetMath.distanceAfter(5, 12, 1.2), 1e-9);
        assertEquals(12.0, FireSheetMath.distanceAfter(50, 12, 1.2), 1e-9);
    }

    @Test
    void horizontalFlattensTheLookAndFallsBackToTheYawWhenVertical() {
        double[] d = FireSheetMath.horizontal(new double[] {0, -0.7, 0.7}, 0);
        assertArrayEquals(new double[] {0, 0, 1}, d, 1e-9, "a look down still sends the wave flat ahead");
        double[] up = FireSheetMath.horizontal(new double[] {0, 1, 0}, 90);
        assertArrayEquals(new double[] {-1, 0, 0}, up, 1e-9, "straight up uses the yaw (90 = -X)");
        double[] nan = FireSheetMath.horizontal(new double[] {Double.NaN, 0, 1}, 0);
        assertArrayEquals(new double[] {0, 0, 1}, nan, 1e-9);
        double[] diag = FireSheetMath.horizontal(new double[] {3, 5, 4}, 0);
        assertEquals(1.0, Math.hypot(diag[0], diag[2]), 1e-9);
        assertEquals(0.0, diag[1]);
    }

    @Test
    void theWaveLeavesTheFootAtShinHeight() {
        double[] s = FireSheetMath.start(new double[] {10, 64, 20}, new double[] {0, 0, 1},
                FireSheetMath.WAVE_FOOT_REACH, FireSheetMath.WAVE_RISE);
        assertArrayEquals(new double[] {10, 64.55, 20.9}, s, 1e-9);
    }

    @Test
    void aCreatureEightBlocksAheadIsInThePathAndOneBehindOrBesideIsNot() {
        double[] start = {0, 0.55, 0.9};
        double[] ahead = {0, 0, 1};
        double[][] a = husk(0, 0, 8.9);
        assertTrue(FireSheetMath.pathHits(start, ahead, FireSheetMath.WAVE_RANGE, a[0], a[1], WAVE_GROW));
        double[][] behind = husk(0, 0, -2);
        assertFalse(FireSheetMath.pathHits(start, ahead, FireSheetMath.WAVE_RANGE, behind[0], behind[1], WAVE_GROW));
        double[][] beside = husk(3.5, 0, 8.9);
        assertFalse(FireSheetMath.pathHits(start, ahead, FireSheetMath.WAVE_RANGE, beside[0], beside[1], WAVE_GROW));
        double[][] edge = husk(1.7, 0, 8.9);
        assertTrue(FireSheetMath.pathHits(start, ahead, FireSheetMath.WAVE_RANGE, edge[0], edge[1], WAVE_GROW),
                "1.7 blocks off the line is still inside the 3 block width plus the creature's half width");
    }

    @Test
    void theWaveIsLowSoSomethingHighAboveTheGroundIsMissed() {
        double[] start = {0, 0.55, 0.9};
        double[][] flying = husk(0, 3.0, 8.9); // a bat well above the shins
        assertFalse(FireSheetMath.pathHits(start, new double[] {0, 0, 1}, 12, flying[0], flying[1], WAVE_GROW));
        double[][] step = husk(0, 0.8, 8.9); // standing 0.8 up: still within the sheet's height
        assertTrue(FireSheetMath.pathHits(start, new double[] {0, 0, 1}, 12, step[0], step[1], WAVE_GROW));
    }

    @Test
    void theRangeEndsTheSheet() {
        double[] start = {0, 0.55, 0.9};
        double[][] far = husk(0, 0, 14.5); // 13.6 from the start: past 12
        assertFalse(FireSheetMath.pathHits(start, new double[] {0, 0, 1}, FireSheetMath.WAVE_RANGE, far[0], far[1],
                WAVE_GROW));
        double[][] near = husk(0, 0, 12.0);
        assertTrue(FireSheetMath.pathHits(start, new double[] {0, 0, 1}, FireSheetMath.WAVE_RANGE, near[0], near[1],
                WAVE_GROW));
    }

    @Test
    void oneStepSweepAgreesWithThePath() {
        double[][] b = husk(0.5, 0, 5);
        double[] from = {0, 0.55, 3.6};
        double[] to = {0, 0.55, 4.8};
        assertTrue(FireSheetMath.sweepHits(from, to, b[0], b[1], WAVE_GROW), "the step reaches the grown box");
        assertFalse(FireSheetMath.sweepHits(new double[] {0, 0.55, 1}, new double[] {0, 0.55, 2.2}, b[0], b[1],
                WAVE_GROW), "a step still 3 blocks short does not");
    }

    @Test
    void theGrowIsSidewaysForTheWidthAlongTheTravelOnlyALittleAndHalfTheHeightUp() {
        assertArrayEquals(new double[] {1.5, 0.4, FireSheetMath.DEPTH_GROW}, FireSheetMath.inflation(new double[] {0, 0, 1}, 3.0, 0.8), 1e-9,
                "travelling +Z: the width is along X");
        assertArrayEquals(new double[] {FireSheetMath.DEPTH_GROW, 0.4, 1.5}, FireSheetMath.inflation(new double[] {1, 0, 0}, 3.0, 0.8), 1e-9,
                "travelling +X: the width is along Z");
        double[] diag = FireSheetMath.inflation(new double[] {Math.sqrt(0.5), 0, Math.sqrt(0.5)}, 3.0, 0.8);
        assertEquals(diag[0], diag[2], 1e-9);
        assertTrue(diag[0] > 1.0 && diag[0] < 1.5);
    }

    @Test
    void theCrescentIsATallClawThatReachesWhatTheLowWaveMisses() {
        double[] crescentStart = {0, FireSheetMath.CRESCENT_RISE, 0.9};
        double[] waveStart = {0, FireSheetMath.WAVE_RISE, 0.9};
        double[][] high = husk(0, 2.2, 5); // a creature standing 2.2 up: the claw reaches it, the low wave does not
        assertTrue(FireSheetMath.pathHits(crescentStart, new double[] {0, 0, 1}, FireSheetMath.CRESCENT_RANGE, high[0], high[1],
                CRESCENT_GROW));
        assertFalse(FireSheetMath.pathHits(waveStart, new double[] {0, 0, 1}, FireSheetMath.WAVE_RANGE, high[0], high[1],
                WAVE_GROW), "the low wave misses what the tall claw catches");
        double[][] wide = husk(2.0, 0, 5);
        assertFalse(FireSheetMath.pathHits(crescentStart, new double[] {0, 0, 1}, FireSheetMath.CRESCENT_RANGE, wide[0], wide[1],
                CRESCENT_GROW), "the claw is narrower than the wave");
        double[][] beyond = husk(0, 0, 10.5);
        assertFalse(FireSheetMath.pathHits(crescentStart, new double[] {0, 0, 1}, FireSheetMath.CRESCENT_RANGE, beyond[0], beyond[1],
                CRESCENT_GROW), "8 blocks is the crescent's range");
    }
}
