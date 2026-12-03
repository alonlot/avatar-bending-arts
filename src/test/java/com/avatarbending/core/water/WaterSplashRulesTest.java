package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterSplashRulesTest {
    @Test
    void aSplashIsFiveToTenBlobs() {
        assertEquals(5, WaterSplashRules.blobCount(0f));
        assertEquals(10, WaterSplashRules.blobCount(1f));
        assertEquals(5, WaterSplashRules.blobCount(Float.NaN));
        assertEquals(10, WaterSplashRules.blobCount(99f));
        for (float p = -1; p <= 2; p += 0.05f) {
            int n = WaterSplashRules.blobCount(p);
            assertTrue(n >= 5 && n <= 10, "blobs " + n + " at power " + p);
        }
    }

    @Test
    void everyPartIsGoneWithinFourteenTicksAndNothingStaysOnTheFloor() {
        assertEquals(14, WaterSplashRules.MAX_LIFE_TICKS);
        assertTrue(WaterSplashRules.maxLife(WaterSplashRules.BLOB_LIFE_TICKS) <= WaterSplashRules.MAX_LIFE_TICKS,
                "blob life incl. the client's random third");
        assertTrue(WaterSplashRules.RING_LIFE_TICKS <= WaterSplashRules.MAX_LIFE_TICKS);
        assertEquals(0, WaterSplashRules.DECAL_TICKS, "no puddle decal");
    }

    @Test
    void blobsAreFlatTonedAndBig() {
        assertTrue(WaterSplashRules.BLOB_TONES >= 2 && WaterSplashRules.BLOB_TONES <= 4);
        assertTrue(WaterSplashRules.blobBlocks(0.2f, 2.5f) >= WaterSplashRules.MIN_BLOB_BLOCKS);
    }

    @Test
    void maxLifeMatchesTheClientsRandomExtra() {
        assertEquals(12, WaterSplashRules.maxLife(10));
        assertEquals(1, WaterSplashRules.maxLife(1));
        assertEquals(1, WaterSplashRules.maxLife(0));
    }
}
