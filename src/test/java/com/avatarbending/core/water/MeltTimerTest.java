package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MeltTimerTest {
    @Test
    void frozenBiomesNeverMelt() {
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.15f, false));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.0f, false));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(-0.5f, true));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(Float.NaN, false));
    }

    @Test
    void knownBiomes() {
        assertEquals(6000, MeltTimer.meltTicks(0.8f, false));   // plains
        assertEquals(2108, MeltTimer.meltTicks(2.0f, false));   // desert
        assertEquals(39000, MeltTimer.meltTicks(0.25f, false)); // taiga
    }

    @Test
    void hotterMeltsFaster() {
        int previous = Integer.MAX_VALUE;
        for (float t = 0.2f; t <= 2.0f; t += 0.1f) {
            int ticks = MeltTimer.meltTicks(t, false);
            assertTrue(ticks <= previous, "t=" + t);
            previous = ticks;
        }
    }

    @Test
    void finiteTimesAreClamped() {
        assertEquals(MeltTimer.MAX_FINITE_MELT_TICKS, MeltTimer.meltTicks(0.16f, false));
        assertEquals(MeltTimer.MIN_MELT_TICKS, MeltTimer.meltTicks(50f, false));
    }

    @Test
    void packedIceLastsThreeTimesLonger() {
        assertEquals(18000, MeltTimer.meltTicks(0.8f, true));
        assertEquals(Integer.MAX_VALUE, MeltTimer.meltTicks(0.1f, true));
    }
}
