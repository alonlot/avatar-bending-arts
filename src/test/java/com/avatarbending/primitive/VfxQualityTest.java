package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VfxQualityTest {

    @Test
    void lowIsTheCheapestTier() {
        assertTrue(VfxQuality.LOW.scaleParticles(100) < VfxQuality.MEDIUM.scaleParticles(100));
        assertTrue(VfxQuality.MEDIUM.scaleParticles(100) < VfxQuality.HIGH.scaleParticles(100));
        assertTrue(VfxQuality.HIGH.scaleParticles(100) < VfxQuality.ULTRA.scaleParticles(100));
    }

    @Test
    void lowNeverProducesZeroParticlesForAPositiveBase() {
        assertTrue(VfxQuality.LOW.scaleParticles(1) >= 1);
        assertTrue(VfxQuality.LOW.scaleParticles(4) >= 1);
    }

    @Test
    void ribbonSegmentsScaleTheSameDirection() {
        assertTrue(VfxQuality.LOW.scaleRibbonSegments(16) < VfxQuality.ULTRA.scaleRibbonSegments(16));
    }

    @Test
    void postChainOnlyRunsOnHighOrAbove() {
        assertFalse(VfxQuality.LOW.postChainEnabled());
        assertFalse(VfxQuality.MEDIUM.postChainEnabled());
        assertTrue(VfxQuality.HIGH.postChainEnabled());
        assertTrue(VfxQuality.ULTRA.postChainEnabled());
    }

    @Test
    void bloomIsOffOnLowCheapOnMediumAndGrowsWithTheTier() {
        assertEquals(0, VfxQuality.LOW.bloomLevels(), "Low must stay genuinely light: no bloom");
        assertTrue(VfxQuality.MEDIUM.bloomLevels() > 0);
        assertTrue(VfxQuality.MEDIUM.bloomFirstLevel() >= 2, "Medium blooms at quarter size or smaller");
        assertTrue(VfxQuality.HIGH.bloomLevels() >= VfxQuality.MEDIUM.bloomLevels());
        assertTrue(VfxQuality.ULTRA.bloomLevels() >= VfxQuality.HIGH.bloomLevels());
        assertTrue(VfxQuality.ULTRA.bloomLevels() <= com.avatarbending.primitive.vfx.BloomMath.MAX_LEVELS);
        assertFalse(VfxQuality.MEDIUM.heatHaze(), "the haze costs a full-screen copy: High and up only");
        assertTrue(VfxQuality.HIGH.heatHaze());
    }

    @Test
    void meshDetailScalesButNeverDropsBelowTheMinimum() {
        assertEquals(4, VfxQuality.LOW.scaleMeshDetail(6, 4));
        assertEquals(12, VfxQuality.HIGH.scaleMeshDetail(12, 4));
        assertTrue(VfxQuality.ULTRA.scaleMeshDetail(12, 4) > 12);
    }

    @Test
    void byNameFallsBackToMediumForGarbage() {
        assertEquals(VfxQuality.HIGH, VfxQuality.byName("high"));
        assertEquals(VfxQuality.MEDIUM, VfxQuality.byName("nonsense"));
        assertEquals(VfxQuality.MEDIUM, VfxQuality.byName(null));
    }
}
