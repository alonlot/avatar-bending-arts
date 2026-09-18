package com.avatarbending.ability.fire;

import com.avatarbending.primitive.VfxQuality;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1D amendment B split: the ability decides a quality-independent BASE count server-side
 * ({@link FireFists#particleCountFor(float)}); each viewer's client scales it with
 * {@link VfxQuality#scaleParticles(int)}. Both halves are guarded here.
 */
class FireFistsVfxCountTest {

    @Test
    void chargeIncreasesTheBaseParticleCount() {
        assertTrue(FireFists.particleCountFor(1f) > FireFists.particleCountFor(0f));
        assertTrue(FireFists.particleCountFor(0.5f) > FireFists.particleCountFor(0f));
    }

    @Test
    void chargeIsClampedSoTheBaseCountIsBounded() {
        assertEquals(FireFists.particleCountFor(1f), FireFists.particleCountFor(7f));
        assertEquals(FireFists.particleCountFor(0f), FireFists.particleCountFor(-3f));
    }

    @Test
    void higherQualityProducesMoreParticlesFromTheSameBaseCount() {
        int base = FireFists.particleCountFor(0.5f);
        assertTrue(VfxQuality.ULTRA.scaleParticles(base) > VfxQuality.LOW.scaleParticles(base));
        assertTrue(VfxQuality.HIGH.scaleParticles(base) > VfxQuality.MEDIUM.scaleParticles(base));
    }

    @Test
    void neverProducesZeroParticlesEvenAtLowQualityAndNoCharge() {
        assertTrue(VfxQuality.LOW.scaleParticles(FireFists.particleCountFor(0f)) >= 1);
    }
}
