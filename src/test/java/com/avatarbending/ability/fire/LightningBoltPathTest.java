package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** The jagged stroke geometry of a lightning bolt (pure maths behind LightningVfx). */
class LightningBoltPathTest {

    private static final double[] SKY = {10.0, 80.0, -4.0};
    private static final double[] GROUND = {9.0, 64.0, -5.0};

    @Test
    void theStrokeStartsAtTheSkyEndsExactlyOnTheStrikePointAndHasSegmentsPlusOnePoints() {
        double[][] pts = LightningBoltPath.stroke(SKY, GROUND, 10, 1.0, 42L);
        assertEquals(11, pts.length);
        assertArrayEquals(SKY, pts[0], 0.0);
        assertArrayEquals(GROUND, pts[10], 0.0, "the stroke must land exactly on the strike point");
    }

    @Test
    void everyPointStaysWithinTheJitterOfTheChord() {
        double jitter = 1.5;
        double[][] pts = LightningBoltPath.stroke(SKY, GROUND, 12, jitter, 7L);
        for (int i = 0; i < pts.length; i++) {
            double t = i / 12.0;
            double[] on = {SKY[0] + (GROUND[0] - SKY[0]) * t, SKY[1] + (GROUND[1] - SKY[1]) * t,
                    SKY[2] + (GROUND[2] - SKY[2]) * t};
            double d = Math.sqrt(Math.pow(pts[i][0] - on[0], 2) + Math.pow(pts[i][1] - on[1], 2)
                    + Math.pow(pts[i][2] - on[2], 2));
            // two independent perpendicular offsets, each within jitter: at most jitter * sqrt(2)
            assertTrue(d <= jitter * Math.sqrt(2) + 1e-9, "point " + i + " strays " + d);
            assertTrue(Double.isFinite(pts[i][0]) && Double.isFinite(pts[i][1]) && Double.isFinite(pts[i][2]));
        }
    }

    @Test
    void theStrokeIsActuallyJaggedNotAStraightRod() {
        double[][] pts = LightningBoltPath.stroke(SKY, GROUND, 10, 1.0, 42L);
        double maxStray = 0;
        for (int i = 1; i < 10; i++) {
            double t = i / 10.0;
            double dx = pts[i][0] - (SKY[0] + (GROUND[0] - SKY[0]) * t);
            double dz = pts[i][2] - (SKY[2] + (GROUND[2] - SKY[2]) * t);
            maxStray = Math.max(maxStray, Math.sqrt(dx * dx + dz * dz));
        }
        assertTrue(maxStray > 0.1, "with a 1-block jitter the stroke must leave the chord, strayed " + maxStray);
    }

    @Test
    void theShapeIsDeterministicInItsSeedAndDiffersBetweenSeeds() {
        assertArrayEquals(LightningBoltPath.stroke(SKY, GROUND, 10, 1.0, 5L)[4],
                LightningBoltPath.stroke(SKY, GROUND, 10, 1.0, 5L)[4], 0.0);
        assertFalse(java.util.Arrays.equals(LightningBoltPath.stroke(SKY, GROUND, 10, 1.0, 5L)[4],
                LightningBoltPath.stroke(SKY, GROUND, 10, 1.0, 6L)[4]));
        assertEquals(LightningBoltPath.seedFor(1.5, 2.5, 3.5), LightningBoltPath.seedFor(1.5, 2.5, 3.5));
        assertNotEquals(LightningBoltPath.seedFor(1.5, 2.5, 3.5), LightningBoltPath.seedFor(1.5, 2.5, 4.5));
    }

    @Test
    void zeroJitterIsTheStraightChordAndAVerticalAndADegenerateChordStillWork() {
        double[][] straight = LightningBoltPath.stroke(SKY, GROUND, 4, 0.0, 1L);
        assertArrayEquals(new double[] {SKY[0] + (GROUND[0] - SKY[0]) / 2, SKY[1] + (GROUND[1] - SKY[1]) / 2,
                SKY[2] + (GROUND[2] - SKY[2]) / 2}, straight[2], 1e-12);
        double[][] vertical = LightningBoltPath.stroke(new double[] {0, 20, 0}, new double[] {0, 0, 0}, 8, 1.0, 3L);
        assertArrayEquals(new double[] {0, 0, 0}, vertical[8], 0.0);
        double[][] degenerate = LightningBoltPath.stroke(GROUND, GROUND, 3, 1.0, 3L);
        for (double[] p : degenerate) {
            assertTrue(Double.isFinite(p[0]) && Double.isFinite(p[1]) && Double.isFinite(p[2]));
        }
    }

    @Test
    void badArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> LightningBoltPath.stroke(SKY, GROUND, 0, 1.0, 1L));
        assertThrows(IllegalArgumentException.class, () -> LightningBoltPath.stroke(SKY, GROUND, 4, -1.0, 1L));
        assertThrows(IllegalArgumentException.class, () -> LightningBoltPath.stroke(SKY, GROUND, 4, Double.NaN, 1L));
    }
}
