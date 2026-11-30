package com.avatarbending.core.air.temple;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.temple.TrialAttempt.Outcome.*;
import static org.junit.jupiter.api.Assertions.*;

class TrialAttemptTest {
    @Test
    void anyContactEndsTheGateRun() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 100);
        assertEquals(FAILED_CONTACT, a.contact());
        assertEquals(FAILED_CONTACT, a.finish(150), "a failed run cannot be finished afterwards");
    }

    @Test
    void finishingInTimePasses() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 100);
        assertEquals(RUNNING, a.tick(500));
        assertEquals(PASSED, a.finish(600));
    }

    @Test
    void finishingLateTimesOut() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 0);
        long limit = TrialParams.of(TrialKind.GATES, 0).limitTicks();
        assertEquals(FAILED_TIMEOUT, a.finish(limit + 1));
        TrialAttempt b = new TrialAttempt(TrialKind.OBSTACLE_COURSE, 0, 0);
        assertEquals(FAILED_TIMEOUT, b.tick(TrialParams.of(TrialKind.OBSTACLE_COURSE, 0).limitTicks() + 1));
    }

    @Test
    void poleFieldCountsDistinctCapsInAnyOrder() {
        TrialAttempt a = new TrialAttempt(TrialKind.POLE_FIELD, 0, 0); // needs 6
        for (int i : new int[]{5, 2, 2, 9, 0}) a.checkpoint(i);
        assertEquals(4, a.progress(), "stepping the same cap twice counts once");
        a.checkpoint(11);
        assertEquals(PASSED, a.checkpoint(3));
    }

    @Test
    void glideRingsMustBeInOrder() {
        TrialAttempt a = new TrialAttempt(TrialKind.WIND_HALLWAY_GLIDE, 0, 0); // needs 4
        a.checkpoint(0);
        assertEquals(RUNNING, a.checkpoint(0), "still inside the ring just counted");
        a.checkpoint(1);
        assertEquals(FAILED_ORDER, a.checkpoint(3));
    }

    @Test
    void racetrackNeedsItsCheckpointsBeforeTheFinishMatCounts() {
        TrialAttempt a = new TrialAttempt(TrialKind.RACETRACK, 0, 0); // needs 3
        assertEquals(RUNNING, a.finish(10), "a shortcut to the mat is not a lap");
        a.checkpoint(0); a.checkpoint(1); a.checkpoint(2);
        assertEquals(PASSED, a.finish(20));
    }

    @Test
    void airballScoresUntilRequired() {
        TrialAttempt a = new TrialAttempt(TrialKind.AIRBALL, 1, 0); // needs 2
        assertEquals(RUNNING, a.point());
        assertEquals(PASSED, a.point());
    }

    @Test
    void strawIgnitionFailsExtinguishingPasses() {
        TrialAttempt good = new TrialAttempt(TrialKind.STRAW_BUNDLE, 0, 0);
        assertEquals(PASSED, good.point());
        TrialAttempt bad = new TrialAttempt(TrialKind.STRAW_BUNDLE, 0, 0);
        assertEquals(FAILED_IGNITED, bad.ignited());
    }

    @Test
    void meditationPassesOnlyAfterItsDurationAndMovingFails() {
        long need = TrialParams.of(TrialKind.MEDITATION, 0).required();
        TrialAttempt a = new TrialAttempt(TrialKind.MEDITATION, 0, 1000);
        assertEquals(RUNNING, a.tick(1000 + need - 1));
        assertEquals(PASSED, a.tick(1000 + need));
        TrialAttempt b = new TrialAttempt(TrialKind.MEDITATION, 0, 0);
        assertEquals(FAILED_MOVED, b.moved());
    }

    @Test
    void baguaCountsNetLapsAndStrayingFails() {
        TrialAttempt a = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0); // needs 3 laps
        double step = Math.PI / 8;
        TrialAttempt.Outcome o = RUNNING;
        for (int i = 0; i <= 16 * 3 && o == RUNNING; i++) o = a.circle(4.0, i * step);
        assertEquals(PASSED, o, "three full laps at radius 4 pass level 1");
        TrialAttempt b = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0);
        b.circle(4.0, 0);
        assertEquals(FAILED_STRAYED, b.circle(8.0, 0.1), "leaving the ring fails");
        TrialAttempt c = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0);
        for (int i = 0; i < 200; i++) c.circle(4.0, (i % 2 == 0) ? 0.0 : 0.3);
        assertEquals(RUNNING, c.outcome(), "shuffling back and forth is not circle walking");
        assertEquals(0, c.progress());
    }

    @Test
    void wrongKindEventsAreIgnored() {
        TrialAttempt a = new TrialAttempt(TrialKind.GATES, 0, 0);
        assertEquals(RUNNING, a.point());
        assertEquals(RUNNING, a.moved());
        assertEquals(RUNNING, a.circle(9, 0));
        assertEquals(RUNNING, a.ignited());
    }

    @org.junit.jupiter.api.Test
    void exactlyThreeLapsWalkedInWorldCoordinatesPass() {
        // Regression: 48 steps of pi/8 round a hair under 6pi in floating point (seen in the
        // GameTest world at x 144.5, z 638.5); a lap walked exactly must still count.
        double cx = 144.5, cz = 638.5;
        for (double ox : new double[] {0.5, 144.5, 30000.5, -2_000_000.5}) {
            TrialAttempt a = new TrialAttempt(TrialKind.BAGUA_CIRCLE, 0, 0);
            TrialAttempt.Outcome o = RUNNING;
            for (int i = 0; i <= 48 && o == RUNNING; i++) {
                double ang = i * Math.PI / 8;
                double x = ox + cx + 4 * Math.cos(ang), z = ox + cz + 4 * Math.sin(ang);
                o = a.circle(Math.hypot(x - ox - cx, z - ox - cz), Math.atan2(z - ox - cz, x - ox - cx));
            }
            assertEquals(PASSED, o, "three exact laps pass (offset " + ox + ")");
        }
    }
}
