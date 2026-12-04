package com.avatarbending.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CleanVfxTest {

    @Test
    void sparksClampToThreeThroughEight() {
        assertEquals(3, CleanVfx.sparkCount(0));
        assertEquals(3, CleanVfx.sparkCount(3));
        assertEquals(5, CleanVfx.sparkCount(5));
        assertEquals(8, CleanVfx.sparkCount(8));
        assertEquals(8, CleanVfx.sparkCount(200));
    }

    @Test
    void dustPuffIsTwoToneAndClamped() {
        CleanVfx.PuffSpec p = CleanVfx.dustPuff(1f, 30);
        assertEquals(0xD9C49A, p.lightRgb());
        assertEquals(0x8A6A44, p.darkRgb());
        assertEquals(1f, p.size());
        assertEquals(30, p.lifetime());
        assertEquals(10, CleanVfx.dustPuff(1f, 2).lifetime());
        assertEquals(55, CleanVfx.dustPuff(1f, 900).lifetime());
        assertEquals(CleanVfx.PUFF_SIZE_MIN, CleanVfx.dustPuff(0f, 20).size());
        assertEquals(CleanVfx.PUFF_SIZE_MAX, CleanVfx.dustPuff(9f, 20).size());
    }

    @Test
    void airStrokesLastTwoToFourTicks() {
        assertEquals(2, CleanVfx.airStrokeLife(0));
        assertEquals(3, CleanVfx.airStrokeLife(3));
        assertEquals(4, CleanVfx.airStrokeLife(40));
    }

    @Test
    void fireBloomIsGoneByTwentyFiveTicks() {
        assertEquals(25, CleanVfx.fireBloomLife(80));
        assertEquals(25, CleanVfx.fireBloomLife(25));
        assertEquals(10, CleanVfx.fireBloomLife(10));
        assertEquals(1, CleanVfx.fireBloomLife(-4));
    }

    @Test
    void waterSplashIsFourteenTicksAtMost() {
        assertEquals(14, CleanVfx.waterSplashLife(60));
        assertEquals(9, CleanVfx.waterSplashLife(9));
        assertEquals(5, CleanVfx.waterBlobs(1));
        assertEquals(7, CleanVfx.waterBlobs(7));
        assertEquals(10, CleanVfx.waterBlobs(99));
    }

    @Test
    void earthChunksAndSlabs() {
        assertEquals(6, CleanVfx.earthChunks(2));
        assertEquals(8, CleanVfx.earthChunks(8));
        assertEquals(10, CleanVfx.earthChunks(30));
        assertEquals(3, CleanVfx.earthSlabs(0));
        assertEquals(4, CleanVfx.earthSlabs(9));
        assertEquals(3, CleanVfx.earthSlabs(3));
    }

    @Test
    void aKnockdownSlideNeverSpawnsMoreThanEightPuffs() {
        assertEquals(8, CleanVfx.slidePuffs(40));
        assertEquals(1, CleanVfx.slidePuffs(0));
        assertEquals(5, CleanVfx.slidePuffs(5));
    }
}
