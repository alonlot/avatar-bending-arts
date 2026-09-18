package com.avatarbending.core;

import com.avatarbending.core.EternalFlameTemperature.Outcome;
import com.avatarbending.core.EternalFlameTemperature.State;
import com.avatarbending.core.EternalFlameTemperature.Tick;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EternalFlameTemperatureTest {

    @Test
    void carriedTickDecaysByTheDecayRate() {
        Tick t = EternalFlameTemperature.tick(0.6f);
        assertEquals(Outcome.BURNING, t.outcome());
        assertEquals(0.6f - EternalFlameTemperature.DECAY_PER_TICK, t.temperature(), 1e-6f);
    }

    @Test
    void startingFlameLastsTwoMinutesUnattendedThenDies() {
        float temp = EternalFlameTemperature.START_TEMP;
        int ticks = 0;
        Outcome last = Outcome.BURNING;
        while (last == Outcome.BURNING && ticks < 10_000) {
            Tick t = EternalFlameTemperature.tick(temp);
            temp = t.temperature();
            last = t.outcome();
            ticks++;
        }
        assertEquals(Outcome.DIED, last);
        // 0.6 / 0.00025 = 2400 ticks; float accumulation may shift it by a tick or two.
        assertTrue(Math.abs(ticks - 2400) <= 3, "died after " + ticks + " ticks");
    }

    @Test
    void tooSmallDiesAtZero() {
        Tick t = EternalFlameTemperature.tick(EternalFlameTemperature.DECAY_PER_TICK / 2f);
        assertEquals(Outcome.DIED, t.outcome());
        assertEquals(0f, t.temperature());
    }

    @Test
    void justAboveZeroStillBurns() {
        Tick t = EternalFlameTemperature.tick(0.01f);
        assertEquals(Outcome.BURNING, t.outcome());
    }

    @Test
    void tooLargeSurgesAndResets() {
        Tick t = EternalFlameTemperature.tick(0.96f);
        assertEquals(Outcome.SURGED, t.outcome());
        assertEquals(EternalFlameTemperature.RESET_TEMP, t.temperature());
    }

    @Test
    void atTheTopOfTheSafeBandDoesNotSurge() {
        Tick t = EternalFlameTemperature.tick(EternalFlameTemperature.SAFE_HIGH);
        assertEquals(Outcome.BURNING, t.outcome());
    }

    @Test
    void feedingRaisesAndCapsAtOne() {
        assertEquals(0.72f, EternalFlameTemperature.feed(0.6f), 1e-6f);
        assertEquals(1f, EternalFlameTemperature.feed(0.95f));
    }

    @Test
    void twoFeedsFromStartStaySafeButThreeSpiralOutOfControl() {
        float t = EternalFlameTemperature.feed(EternalFlameTemperature.feed(0.6f));
        assertEquals(Outcome.BURNING, EternalFlameTemperature.tick(t).outcome());
        assertEquals(Outcome.SURGED,
                EternalFlameTemperature.tick(EternalFlameTemperature.feed(t)).outcome());
    }

    @Test
    void tooltipBands() {
        assertEquals(State.WAVERING, EternalFlameTemperature.state(0.2f));
        assertEquals(State.STEADY, EternalFlameTemperature.state(0.35f));
        assertEquals(State.STEADY, EternalFlameTemperature.state(0.6f));
        assertEquals(State.STEADY, EternalFlameTemperature.state(0.85f));
        assertEquals(State.ROARING, EternalFlameTemperature.state(0.9f));
    }
}
