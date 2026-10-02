package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FlameKnivesMathTest {
    private static final double EPS = 1e-9;

    // ---- slash arc ----

    @Test
    void slashSweepsFromTheCastersRightToTheirLeftInFrontOfThem() {
        // Looking along +Z (south): the caster's right is -X (west), their left is +X.
        double[][] arc = FlameKnivesMath.slashArc(10, 64, 5, 0, 0, 1);
        assertEquals(FlameKnivesMath.SLASH_POINTS, arc.length);
        assertTrue(arc[0][0] < 10 - 0.5, "the stroke starts well out on the right (-X), was x=" + arc[0][0]);
        assertTrue(arc[arc.length - 1][0] > 10 + 0.5, "and ends across the body on the left (+X)");
        for (int i = 1; i < arc.length; i++) {
            assertTrue(arc[i][0] > arc[i - 1][0], "x must increase monotonically along the stroke");
        }
        for (double[] p : arc) {
            assertTrue(p[2] > 5 + 0.9, "every point is out in front of the eye, was z=" + p[2]);
        }
    }

    @Test
    void slashIsAChopDownwardNotAFlatSweep() {
        double[][] arc = FlameKnivesMath.slashArc(0, 64, 0, 0, 0, 1);
        assertTrue(arc[0][1] > 64, "starts above the eye line");
        assertTrue(arc[arc.length - 1][1] < 64, "ends below the eye line");
        assertEquals(FlameKnivesMath.SLASH_DROP, arc[0][1] - arc[arc.length - 1][1], 1e-9);
    }

    @Test
    void slashKeepsTheReachFromTheEyeWhateverThePlayerFaces() {
        for (double yawDeg = 0; yawDeg < 360; yawDeg += 37) {
            double yaw = Math.toRadians(yawDeg);
            double lx = -Math.sin(yaw), lz = Math.cos(yaw);
            double[][] arc = FlameKnivesMath.slashArc(3, 70, -8, lx, 0, lz);
            for (double[] p : arc) {
                double dx = p[0] - 3, dz = p[2] + 8;
                double horizontal = Math.sqrt(dx * dx + dz * dz);
                assertEquals(FlameKnivesMath.SLASH_REACH, horizontal, 1e-9, "yaw " + yawDeg);
            }
        }
    }

    @Test
    void slashIsSymmetricAboutTheLookVector() {
        // Looking along +X: the stroke's ends mirror across the look axis (equal depth, opposite sides).
        double[][] arc = FlameKnivesMath.slashArc(0, 0, 0, 1, 0, 0);
        double first = arc[0][2], last = arc[arc.length - 1][2];
        assertEquals(-last, first, 1e-9);
        assertEquals(arc[0][0], arc[arc.length - 1][0], 1e-9, "equal depth at both ends");
    }

    @Test
    void slashHandlesLookingStraightUpOrDownWithoutNaN() {
        for (double ly : new double[] {1, -1}) {
            double[][] arc = FlameKnivesMath.slashArc(0, 64, 0, 0, ly, 0);
            assertEquals(FlameKnivesMath.SLASH_POINTS, arc.length);
            for (double[] p : arc) for (double c : p) assertTrue(Double.isFinite(c), "finite");
        }
    }

    @Test
    void slashRejectsADegenerateLook() {
        assertEquals(0, FlameKnivesMath.slashArc(0, 0, 0, 0, 0, 0).length);
        assertEquals(0, FlameKnivesMath.slashArc(0, 0, 0, Double.NaN, 0, 1).length);
        assertEquals(0, FlameKnivesMath.slashArc(Double.POSITIVE_INFINITY, 0, 0, 0, 0, 1).length);
    }

    // ---- beam march ----

    @Test
    void anOpenBeamRunsItsFullRange() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(10, 8);
        assertTrue(m.active());
        assertEquals(0.0, m.start(), EPS);
        m.finish();
        assertFalse(m.active());
        assertEquals(10.0, m.length(), EPS);
    }

    @Test
    void anUncutBlockEndsTheBeamWhereItWas() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(10, 8);
        m.stopAt(4.25);
        assertFalse(m.active());
        assertEquals(4.25, m.length(), EPS);
    }

    @Test
    void aCutFixtureLetsTheBeamContinueFromJustPastIt() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(10, 8);
        m.passThrough(3.0);
        assertTrue(m.active());
        assertEquals(3.0 + FlameKnivesMath.BeamMarch.PIERCE_NUDGE, m.start(), EPS);
        m.stopAt(6.0);
        assertEquals(6.0, m.length(), EPS);
    }

    @Test
    void aDegenerateHitAtDistanceZeroStillMakesProgressAndTheLoopTerminates() {
        // A clip that keeps reporting distance 0 must not spin: every cut advances at least
        // MIN_ADVANCE, and the march is bounded by maxCuts + 1 clips.
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(10, 8);
        int guard = 0;
        double last = -1;
        while (m.active()) {
            assertTrue(m.start() > last, "start must strictly advance");
            last = m.start();
            m.passThrough(0.0);
            assertTrue(++guard <= 9, "the march must be bounded by maxCuts + 1 clips");
        }
        assertEquals(9, guard);
        assertEquals(9, m.segments());
    }

    @Test
    void theMarchStopsAfterMaxCutsPlusOneClipsEvenWithRangeLeft() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(100, 2);
        m.passThrough(1);
        m.passThrough(2);
        assertTrue(m.active(), "the third clip may still find the wall or open air");
        m.passThrough(3);
        assertFalse(m.active(), "but there is no fourth");
    }

    @Test
    void theMarchStopsOnceItHasRunOutOfRange() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(5, 8);
        m.passThrough(4.99);
        assertFalse(m.active(), "past the range there is nothing left to clip");
        assertEquals(5.0, m.length(), EPS, "the visible beam never exceeds the range");
    }

    @Test
    void aHitReportedBeyondTheRangeIsClamped() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(5, 8);
        m.stopAt(99);
        assertEquals(5.0, m.length(), EPS);
    }

    @Test
    void nonFiniteInputsCannotPoisonTheMarch() {
        FlameKnivesMath.BeamMarch m = new FlameKnivesMath.BeamMarch(Double.NaN, 8);
        assertFalse(m.active(), "a NaN range gives an inactive march");
        FlameKnivesMath.BeamMarch n = new FlameKnivesMath.BeamMarch(10, 8);
        n.passThrough(Double.NaN);
        assertTrue(Double.isFinite(n.start()));
        assertTrue(n.start() > 0, "still advanced");
    }
}
