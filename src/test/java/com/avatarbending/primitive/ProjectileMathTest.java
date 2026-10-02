package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Swept collision maths for travelling constructs (Plan 1D T1+FFP, ruling R-PROJ). */
class ProjectileMathTest {

    private static final double EPS = 1e-9;

    /** Segment from (fx,0,0) to (tx,0,0) against a box spanning x in [x0,x1], |y|,|z| <= 1. */
    private static double alongX(double fx, double tx, double x0, double x1) {
        return ProjectileMath.segmentBoxEntry(fx, 0, 0, tx, 0, 0, x0, -1, -1, x1, 1, 1);
    }

    @Test
    void aSegmentThatCrossesTheBoxReportsTheEntryFraction() {
        assertEquals(0.4, alongX(0, 10, 4, 5), EPS);
    }

    @Test
    void aSegmentStartingInsideTheBoxHitsAtZero() {
        assertEquals(0.0, alongX(4.5, 10, 4, 5), EPS);
    }

    @Test
    void aSegmentThatStopsShortOfTheBoxMisses() {
        assertEquals(ProjectileMath.MISS, alongX(0, 3.9, 4, 5), EPS);
    }

    @Test
    void aBoxBehindTheStartMisses() {
        assertEquals(ProjectileMath.MISS, alongX(0, 10, -5, -4), EPS);
    }

    @Test
    void aThinBoxBetweenTwoStepEndpointsIsStillHit() {
        // The tunnelling case: a 0.3-thick target sits between the step's start (x=0) and end
        // (x=2.5), so neither endpoint is inside it. Only a swept test finds it.
        double t = alongX(0, 2.5, 1.1, 1.4);
        assertEquals(1.1 / 2.5, t, EPS);
        assertTrue(t >= 0 && t <= 1);
    }

    @Test
    void aSegmentPassingBesideTheBoxMisses() {
        double t = ProjectileMath.segmentBoxEntry(0, 5, 0, 10, 5, 0, 4, -1, -1, 5, 1, 1);
        assertEquals(ProjectileMath.MISS, t, EPS);
    }

    @Test
    void aSegmentParallelToASlabHitsOnlyWhileInsideThatSlab() {
        // dz = 0: the z slab never constrains the entry, but the start z must lie inside it.
        assertEquals(0.4, alongX(0, 10, 4, 5), EPS);
        assertEquals(ProjectileMath.MISS,
                ProjectileMath.segmentBoxEntry(0, 0, 3, 10, 0, 3, 4, -1, -1, 5, 1, 1), EPS);
    }

    @Test
    void aDiagonalSegmentFindsTheFirstFaceItCrosses() {
        // From the origin towards (10,10,10); the unit box [4,5]^3 is entered at t=0.4.
        assertEquals(0.4, ProjectileMath.segmentBoxEntry(0, 0, 0, 10, 10, 10, 4, 4, 4, 5, 5, 5), EPS);
    }

    @Test
    void aZeroLengthSegmentHitsOnlyWhenItIsInsideTheBox() {
        assertEquals(0.0, ProjectileMath.segmentBoxEntry(4.5, 0, 0, 4.5, 0, 0, 4, -1, -1, 5, 1, 1), EPS);
        assertEquals(ProjectileMath.MISS,
                ProjectileMath.segmentBoxEntry(0, 0, 0, 0, 0, 0, 4, -1, -1, 5, 1, 1), EPS);
    }

    @Test
    void nonFiniteInputMatchesNothing() {
        assertEquals(ProjectileMath.MISS, alongX(Double.NaN, 10, 4, 5), EPS);
        assertEquals(ProjectileMath.MISS, alongX(0, Double.POSITIVE_INFINITY, 4, 5), EPS);
        assertEquals(ProjectileMath.MISS, alongX(0, 10, Double.NaN, 5), EPS);
    }

    @Test
    void anInvertedBoxMatchesNothing() {
        assertEquals(ProjectileMath.MISS, alongX(0, 10, 5, 4), EPS);
    }

    @Test
    void theNearerOfAnEntityAndABlockWins() {
        assertTrue(ProjectileMath.entityIsNearer(0.3, 0.6), "entity in front of the wall");
        assertFalse(ProjectileMath.entityIsNearer(0.7, 0.6), "wall in front of the entity");
    }

    @Test
    void anEntityWinsATieWithTheBlock() {
        assertTrue(ProjectileMath.entityIsNearer(0.5, 0.5));
    }

    @Test
    void aMissOnOneSideLetsTheOtherSideWin() {
        assertTrue(ProjectileMath.entityIsNearer(0.9, ProjectileMath.MISS), "no block in the way");
        assertFalse(ProjectileMath.entityIsNearer(ProjectileMath.MISS, 0.2), "no entity to hit");
        assertFalse(ProjectileMath.entityIsNearer(ProjectileMath.MISS, ProjectileMath.MISS), "nothing at all");
    }

    @Test
    void lifeCoversTheRangeAtTheGivenSpeedPlusTheMargin() {
        assertEquals(8 + 2, ProjectileMath.lifeTicksFor(18, 2.5, 2));   // 7.2 -> 8 ticks
        assertEquals(12 + 3, ProjectileMath.lifeTicksFor(18, 1.5, 3));  // exactly 12 ticks
        assertEquals(1, ProjectileMath.lifeTicksFor(1, 5, 0));
    }

    @Test
    void lifeNeverFallsShortOfTheRange() {
        for (double speed = 0.3; speed <= 4.0; speed += 0.137) {
            int life = ProjectileMath.lifeTicksFor(18, speed, 0);
            assertTrue(life * speed >= 18 - 1e-9, "speed " + speed + " life " + life);
        }
    }

    @Test
    void lifeRejectsANonPositiveOrNonFiniteSpeedAndRange() {
        assertThrows(IllegalArgumentException.class, () -> ProjectileMath.lifeTicksFor(18, 0, 2));
        assertThrows(IllegalArgumentException.class, () -> ProjectileMath.lifeTicksFor(18, -1, 2));
        assertThrows(IllegalArgumentException.class, () -> ProjectileMath.lifeTicksFor(18, Double.NaN, 2));
        assertThrows(IllegalArgumentException.class, () -> ProjectileMath.lifeTicksFor(-1, 2, 2));
    }

    @Test
    void lifeIsCappedSoAnAbsurdRequestCannotKeepAnEntityForever() {
        assertEquals(ProjectileMath.MAX_LIFE_TICKS, ProjectileMath.lifeTicksFor(1e9, 0.01, 2));
    }

    @Test
    void blockHitFractionIsDistanceOverSegmentLengthClamped() {
        assertEquals(0.5, ProjectileMath.blockHitFraction(1.25, 2.5), EPS);
        assertEquals(1.0, ProjectileMath.blockHitFraction(3.0, 2.5), EPS);
        assertEquals(0.0, ProjectileMath.blockHitFraction(0.0, 2.5), EPS);
        assertEquals(0.0, ProjectileMath.blockHitFraction(1.0, 0.0), EPS, "a zero-length step hits at its start");
    }

    @Test
    void aStepThatFitsIsFlownWholeAndTheLastOneIsShortenedToTheRange() {
        assertEquals(1.0, ProjectileMath.stepScale(10, 2.5), EPS, "plenty of range left");
        assertEquals(1.0, ProjectileMath.stepScale(2.5, 2.5), EPS, "exactly one step left");
        assertEquals(0.2, ProjectileMath.stepScale(0.5, 2.5), EPS, "0.5 of a 2.5 step left");
        assertEquals(0.0, ProjectileMath.stepScale(0.0, 2.5), EPS);
        assertEquals(0.0, ProjectileMath.stepScale(-1.0, 2.5), EPS);
        assertEquals(1.0, ProjectileMath.stepScale(5.0, 0.0), EPS, "a zero-length step has nothing to clamp");
    }

    @Test
    void aFlightIsSpentOnlyOnceItsRangeIsUsedUp() {
        assertFalse(ProjectileMath.isSpent(0.5));
        assertFalse(ProjectileMath.isSpent(2e-6));
        assertTrue(ProjectileMath.isSpent(0.0));
        assertTrue(ProjectileMath.isSpent(1e-9), "float residue from repeated subtraction counts as spent");
        assertTrue(ProjectileMath.isSpent(-0.1));
        assertTrue(ProjectileMath.isSpent(Double.NaN));
    }

    /** The loop FireProjectileConstruct runs, on bare numbers: total travel must equal the range
     *  for any speed, never overshoot by part of a step. */
    @Test
    void flyingStepByStepCoversExactlyTheRangeAtAnySpeed() {
        for (double speed = 0.3; speed <= 6.0; speed += 0.173) {
            double remaining = 18.0;
            double travelled = 0;
            int steps = 0;
            while (!ProjectileMath.isSpent(remaining) && steps < 1000) {
                double step = speed * ProjectileMath.stepScale(remaining, speed);
                travelled += step;
                remaining -= step;
                steps++;
            }
            assertEquals(18.0, travelled, 1e-6, "speed " + speed);
            assertEquals((int) Math.ceil(18.0 / speed - 1e-9), steps, "speed " + speed);
        }
    }
}
