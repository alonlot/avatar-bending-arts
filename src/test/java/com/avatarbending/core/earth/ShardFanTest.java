package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShardFanTest {
    @Test
    void aFanOfUnitVectorsCentredOnTheLook() {
        List<double[]> fan = ShardFan.directions(0f, 0f, 6, 30f);
        assertEquals(6, fan.size());
        double sumX = 0;
        for (double[] d : fan) {
            assertEquals(1.0, Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), 1e-6);
            assertTrue(d[2] > 0.8, "yaw 0 looks along +Z");
            sumX += d[0];
        }
        assertEquals(0.0, sumX, 1e-6, "symmetric about the look");
    }

    @Test
    void countIsBoundedAndNanIsSafe() {
        assertEquals(1, ShardFan.directions(0f, 0f, 0, 30f).size());
        assertEquals(ShardFan.MAX_SHARDS, ShardFan.directions(0f, 0f, 500, 30f).size());
        for (double c : ShardFan.directions(Float.NaN, Float.NaN, 3, Float.NaN).get(0)) assertTrue(Double.isFinite(c));
    }

    @Test
    void theCloudOpensAndFillsAsTheHoldGrows() {
        assertTrue(ShardFan.gatherSpread(0f, 30f) < ShardFan.gatherSpread(0.5f, 30f));
        assertTrue(ShardFan.gatherSpread(0.5f, 30f) < ShardFan.gatherSpread(1f, 30f));
        assertEquals(30f, ShardFan.gatherSpread(1f, 30f), 1e-6);
        assertEquals(1, ShardFan.gathered(0f, 6));
        assertEquals(6, ShardFan.gathered(1f, 6));
        assertEquals(6, ShardFan.gathered(5f, 6));
        assertEquals(1, ShardFan.gathered(Float.NaN, 6));
    }
}
