package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterTorrentRulesTest {
    @Test
    void fullChargeBlastIsAboutOnePointTwoBlocksThick() {
        float size = WaterBulletRules.size(WaterBulletRules.Shot.BLAST, Float.NaN, 1f);
        assertEquals(1.2f, WaterTorrentRules.width(size), 0.05f);
    }

    @Test
    void widthGrowsWithSizeAndIsClamped() {
        assertTrue(WaterTorrentRules.width(1.5f) > WaterTorrentRules.width(0.8f));
        assertEquals(WaterTorrentRules.MIN_WIDTH, WaterTorrentRules.width(0f), 1e-6);
        assertEquals(WaterTorrentRules.MAX_WIDTH, WaterTorrentRules.width(9f), 1e-6);
        assertEquals(WaterTorrentRules.MIN_WIDTH, WaterTorrentRules.width(Float.NaN), 1e-6);
    }

    @Test
    void onlyTheChargedBlastIsATorrent() {
        assertTrue(WaterTorrentRules.isTorrent(WaterBulletRules.Shot.BLAST));
        assertFalse(WaterTorrentRules.isTorrent(WaterBulletRules.Shot.BULLET));
        assertFalse(WaterTorrentRules.isTorrent(WaterBulletRules.Shot.ICE_SLUG));
    }

    @Test
    void strandsTwistAlongTheColumnAndWithTime() {
        assertNotEquals(WaterTorrentRules.twist(0.2, 10, 0f, 0), WaterTorrentRules.twist(0.6, 10, 0f, 0), 1e-9);
        assertNotEquals(WaterTorrentRules.twist(0.2, 10, 0f, 0), WaterTorrentRules.twist(0.2, 10, 5f, 0), 1e-9);
        assertNotEquals(WaterTorrentRules.twist(0.2, 10, 0f, 0), WaterTorrentRules.twist(0.2, 10, 0f, 1), 1e-9);
    }
}
