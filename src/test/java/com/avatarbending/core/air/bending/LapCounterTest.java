package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LapCounterTest {
    private static int walkCircle(LapCounter c, double turns, double radius, int stepsPerTurn, int sign) {
        int pulses = 0;
        int steps = (int) Math.round(turns * stepsPerTurn);
        for (int i = 0; i <= steps; i++) {
            double a = sign * 2 * Math.PI * i / stepsPerTurn;
            if (c.sample(radius * Math.cos(a), radius * Math.sin(a))) pulses++;
        }
        return pulses;
    }

    @Test
    void walkingAStraightLineIsNoLap() {
        LapCounter c = new LapCounter();
        for (int i = 0; i < 100; i++) c.sample(i * 0.3, 0);
        assertEquals(0, c.laps());
    }

    @Test
    void circlesCountAsLapsEitherWayRoundWithOnePulsePerLap() {
        LapCounter cw = new LapCounter();
        assertEquals(2, walkCircle(cw, 2.6, 3, 40, 1));
        assertEquals(2, cw.laps());
        LapCounter ccw = new LapCounter();
        walkCircle(ccw, 1.2, 3, 40, -1);
        assertEquals(1, ccw.laps(), "Baguazhang walks both directions");
    }

    @Test
    void standingStillAndJitterDoNotTurn() {
        LapCounter c = new LapCounter();
        for (int i = 0; i < 200; i++) c.sample(0.01 * Math.cos(i), 0.01 * Math.sin(i));
        assertEquals(0, c.laps(), "sub-step jitter is not walking");
    }

    @Test
    void wakePowerScalesWithLapsToThree() {
        assertEquals(0.15f, WakePower.of(0), 1e-6f);
        assertTrue(WakePower.of(1) < WakePower.of(2));
        assertEquals(1f, WakePower.of(WakePower.FULL_LAPS), 1e-6f);
        assertEquals(1f, WakePower.of(10), 1e-6f);
    }

    @org.junit.jupiter.api.Test
    void theHeadingIsTheDirectionOfTheLastRealStep() {
        LapCounter c = new LapCounter();
        org.junit.jupiter.api.Assertions.assertTrue(Double.isNaN(c.heading()), "no step yet");
        c.sample(0, 0);
        c.sample(0, 0.01); // standing: not a step
        org.junit.jupiter.api.Assertions.assertTrue(Double.isNaN(c.heading()), "a creep is not a step");
        c.sample(0, 1.0); // walking along +z
        org.junit.jupiter.api.Assertions.assertEquals(Math.PI / 2, c.heading(), 1e-9);
    }
}
