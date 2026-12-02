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

    @Test
    void theCloudIsSixToTenShardsInAThirtyToFortyDegreeFan() {
        assertTrue(ShardFan.CLOUD >= 6 && ShardFan.CLOUD <= 10);
        assertTrue(ShardFan.SPREAD >= 30f && ShardFan.SPREAD <= 40f);
        List<double[]> fan = ShardFan.directions(0f, 0f, ShardFan.CLOUD, ShardFan.SPREAD);
        double[] first = fan.get(0), last = fan.get(fan.size() - 1);
        double angle = Math.toDegrees(Math.acos(first[0] * last[0] + first[1] * last[1] + first[2] * last[2]));
        assertEquals(ShardFan.SPREAD, angle, 1e-3);
    }

    @Test
    void theHoldDamageIsSplitAcrossTheShardsWithoutGrowing() {
        float each = ShardFan.damageEach(ShardFan.TOTAL_DAMAGE, ShardFan.CLOUD);
        assertEquals(ShardFan.TOTAL_DAMAGE, each * ShardFan.CLOUD, 1e-4);
        assertEquals(0f, ShardFan.damageEach(Float.NaN, 4));
        assertEquals(5f, ShardFan.damageEach(5f, 0), "a count under 1 reads as 1");
    }

    @Test
    void yawPitchPointsAShardAlongItsDirection() {
        for (double[] d : ShardFan.directions(37f, -20f, 5, 36f)) {
            float[] r = ShardFan.yawPitch(d[0], d[1], d[2]);
            List<double[]> back = ShardFan.directions(r[0], r[1], 1, 0f);
            assertArrayEquals(d, back.get(0), 1e-5);
        }
        assertArrayEquals(new float[] {0f, 0f}, ShardFan.yawPitch(0, 0, 0));
        assertArrayEquals(new float[] {0f, 0f}, ShardFan.yawPitch(Double.NaN, 1, 1));
    }

    @Test
    void tiltAlternatesShardsAboveAndBelowTheLook() {
        List<double[]> fan = ShardFan.directions(0f, 0f, 8, 36f, ShardFan.TILT);
        for (int i = 0; i < fan.size(); i++) {
            double[] d = fan.get(i);
            assertEquals(1.0, Math.sqrt(d[0] * d[0] + d[1] * d[1] + d[2] * d[2]), 1e-6);
            assertTrue(i % 2 == 0 ? d[1] < 0 : d[1] > 0, "alternate shards sit above and below the look");
        }
        assertEquals(ShardFan.directions(0f, 0f, 5, 36f).size(), ShardFan.directions(0f, 0f, 5, 36f, Float.NaN).size());
    }
}
