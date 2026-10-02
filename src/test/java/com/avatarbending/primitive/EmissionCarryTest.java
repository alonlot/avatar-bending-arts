package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * A sustained emitter's base count is PER CLIENT TICK. Its total over time must follow the
 * viewer's quality factor exactly like a one-shot's - {@link VfxQuality#scaleParticles}'s
 * "never round a positive base to zero" rule would otherwise turn LOW's 0.25x into 1x for a
 * base of 1 (4x too many particles, forever).
 */
class EmissionCarryTest {

    private static int total(int base, float factor, int ticks) {
        EmissionCarry carry = new EmissionCarry();
        int sum = 0;
        for (int i = 0; i < ticks; i++) {
            int n = carry.take(base, factor);
            assertTrue(n >= 0);
            sum += n;
        }
        return sum;
    }

    @Test
    void totalOverTimeFollowsTheQualityFactorEvenForTinyBases() {
        assertEquals(25, total(1, VfxQuality.LOW.particleFactor(), 100), "LOW, base 1/tick");
        assertEquals(55, total(1, VfxQuality.MEDIUM.particleFactor(), 100));
        assertEquals(300, total(3, VfxQuality.HIGH.particleFactor(), 100));
        assertEquals(525, total(3, VfxQuality.ULTRA.particleFactor(), 100));
    }

    @Test
    void zeroBaseOrFactorEmitsNothing() {
        assertEquals(0, total(0, 1f, 50));
        assertEquals(0, total(5, 0f, 50));
    }

    @Test
    void perTickCountIsCappedLikeAOneShot() {
        EmissionCarry carry = new EmissionCarry();
        assertTrue(carry.take(512, 1.75f) <= Math.round(512 * 1.75f));
    }
}
