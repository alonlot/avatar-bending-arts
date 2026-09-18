package com.avatarbending.client.vfx;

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
    void byNameFallsBackToMediumForGarbage() {
        assertEquals(VfxQuality.HIGH, VfxQuality.byName("high"));
        assertEquals(VfxQuality.MEDIUM, VfxQuality.byName("nonsense"));
        assertEquals(VfxQuality.MEDIUM, VfxQuality.byName(null));
    }
}
