package com.avatarbending.ability.fire;

import com.avatarbending.primitive.VfxQuality;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FireFistsVfxCountTest {

    @Test
    void chargeIncreasesParticleCount() {
        int tap = FireFists.particleCountFor(VfxQuality.MEDIUM, 0f);
        int full = FireFists.particleCountFor(VfxQuality.MEDIUM, 1f);
        assertTrue(full > tap);
    }

    @Test
    void higherQualityProducesMoreParticlesAtTheSameCharge() {
        int low = FireFists.particleCountFor(VfxQuality.LOW, 0.5f);
        int ultra = FireFists.particleCountFor(VfxQuality.ULTRA, 0.5f);
        assertTrue(ultra > low);
    }

    @Test
    void neverProducesZeroParticles() {
        assertTrue(FireFists.particleCountFor(VfxQuality.LOW, 0f) >= 1);
    }
}
