package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BendingBarMathTest {
    @Test
    void aboveHotbarIsCentred() {
        var first = BendingBarMath.slotRect(false, 0, 400, 300, 50);
        var last = BendingBarMath.slotRect(false, 4, 400, 300, 50);
        assertEquals(146, first.x());
        assertEquals(230, first.y());
        assertEquals(20, first.w());
        assertEquals(400 - (last.x() + 20), first.x());
        assertEquals(22, BendingBarMath.slotRect(false, 1, 400, 300, 50).x() - first.x());
    }

    @Test
    void leftIsVerticalAndCentred() {
        var a = BendingBarMath.slotRect(true, 0, 400, 300, 50);
        var e = BendingBarMath.slotRect(true, 4, 400, 300, 50);
        assertEquals(a.x(), e.x());
        assertEquals(300 - (e.y() + 20), a.y());
        assertEquals(22, BendingBarMath.slotRect(true, 1, 400, 300, 50).y() - a.y());
    }

    @Test
    void sweepFractionUsesTheLargestDenominator() {
        assertEquals(0f, BendingBarMath.sweepFraction(0, 100, 100));
        assertEquals(0.5f, BendingBarMath.sweepFraction(50, 100, 80), 1e-6f);
        assertEquals(0.5f, BendingBarMath.sweepFraction(50, 20, 100), 1e-6f);
        assertEquals(1f, BendingBarMath.sweepFraction(50, 0, 0), 1e-6f);
    }

    @Test
    void rememberMaxResetsAtZero() {
        assertEquals(80, BendingBarMath.rememberMax(60, 80));
        assertEquals(80, BendingBarMath.rememberMax(80, 30));
        assertEquals(0, BendingBarMath.rememberMax(80, 0));
    }

    @Test
    void secondsRoundUp() {
        assertEquals("", BendingBarMath.secondsLabel(0));
        assertEquals("1", BendingBarMath.secondsLabel(1));
        assertEquals("1", BendingBarMath.secondsLabel(20));
        assertEquals("2", BendingBarMath.secondsLabel(21));
    }

    @Test
    void toastHoldsThenFades() {
        assertEquals(1f, BendingBarMath.toastAlpha(0));
        assertEquals(1f, BendingBarMath.toastAlpha(10));
        assertEquals(0.5f, BendingBarMath.toastAlpha(15), 1e-6f);
        assertEquals(0f, BendingBarMath.toastAlpha(20));
        assertEquals(0f, BendingBarMath.toastAlpha(99));
    }

    private static int area(List<int[]> runs) {
        int a = 0;
        for (int[] r : runs) a += r[2] - r[1];
        return a;
    }

    @Test
    void sweepCoversTheRightFractionClockwise() {
        assertEquals(0, area(BendingBarMath.sweepRuns(20, 0f)));
        assertEquals(400, area(BendingBarMath.sweepRuns(20, 1f)));
        assertEquals(200, area(BendingBarMath.sweepRuns(20, 0.5f)));
        assertEquals(100, area(BendingBarMath.sweepRuns(20, 0.25f)));
        for (int[] r : BendingBarMath.sweepRuns(20, 0.25f)) {
            assertTrue(r[0] < 10, "top half only");
            assertTrue(r[1] >= 10, "right half only");
        }
        for (int[] r : BendingBarMath.sweepRuns(20, 0.5f)) assertTrue(r[1] >= 10);
    }

    @Test
    void stepSkipsEmptyAndWraps() {
        boolean[] f = {true, false, true, false, false};
        assertEquals(2, BendingBarMath.step(f, 0, 1));
        assertEquals(0, BendingBarMath.step(f, 2, 1));
        assertEquals(2, BendingBarMath.step(f, 0, -1));
        assertEquals(2, BendingBarMath.step(f, 3, -1));
        assertEquals(-1, BendingBarMath.step(new boolean[]{true, false, false}, 0, 1));
        assertEquals(-1, BendingBarMath.step(new boolean[]{false, false}, 0, 1));
    }
}
