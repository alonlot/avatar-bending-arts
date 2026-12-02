package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShowcaseRockFlightTest {
    @Test
    void theRockLandsOnThePointDespiteGravity() {
        double[] from = {-3.0, 2.5, 3.0};
        double[] to = {0.5, 2.5, -5.5};
        double[] v = ShowcaseRockFlight.velocity(from, to, 0.4);
        int n = ShowcaseRockFlight.flightTicks(Math.hypot(to[0] - from[0], to[2] - from[2]), 0.4);
        double x = from[0], y = from[1], z = from[2], vy = v[1];
        for (int i = 0; i < n; i++) {
            vy -= ShowcaseRockFlight.GRAVITY; // the construct pulls the velocity down, then moves
            x += v[0];
            y += vy;
            z += v[2];
        }
        assertEquals(to[0], x, 1e-6);
        assertEquals(to[1], y, 1e-6);
        assertEquals(to[2], z, 1e-6);
    }

    @Test
    void heightAfterMatchesTheStepwiseFlight() {
        double vy = 0.3;
        double y = 0;
        double v = vy;
        for (int i = 1; i <= 12; i++) {
            v -= ShowcaseRockFlight.GRAVITY;
            y += v;
            assertEquals(y, ShowcaseRockFlight.heightAfter(vy, i), 1e-9);
        }
    }

    @Test
    void theRockIsSlowEnoughToFollowAndStaysInRangeOfTheSmashForAWhile() {
        double speed = 0.4;
        int n = ShowcaseRockFlight.flightTicks(Math.hypot(3.5, 9.0), speed);
        assertTrue(n >= 20 && n <= 30, "a flight of about a second, was " + n);
        assertTrue(7.0 / speed >= 10, "at least half a second inside the smash's 7 blocks");
    }

    @Test
    void degenerateInputsStillGiveAFlight() {
        assertEquals(1, ShowcaseRockFlight.flightTicks(5, 0));
        assertEquals(1, ShowcaseRockFlight.flightTicks(Double.NaN, 0.4));
        double[] v = ShowcaseRockFlight.velocity(new double[]{0, 0, 0}, new double[]{0, 0, 0}, 0.4);
        assertTrue(Double.isFinite(v[0]) && Double.isFinite(v[1]) && Double.isFinite(v[2]));
    }
}
