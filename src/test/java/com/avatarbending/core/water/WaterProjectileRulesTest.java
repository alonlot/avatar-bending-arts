package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterProjectileRulesTest {
    @Test
    void liquidHitsAtItsDamageAndIceByBrittleness() {
        assertEquals(4f, WaterProjectileRules.impactDamage(4f, false, 1f), 1e-6f);
        // Novice ice (brittleness 1): 4 * 1.25 * 0.5
        assertEquals(2.5f, WaterProjectileRules.impactDamage(4f, true, 1f), 1e-6f);
        // Phase Change ice (0.1): nearly the full bonus
        assertEquals(4f * 1.25f * 0.95f, WaterProjectileRules.impactDamage(4f, true, 0.1f), 1e-5f);
        assertTrue(WaterProjectileRules.impactDamage(4f, true, 0f) > WaterProjectileRules.impactDamage(4f, false, 0f),
                "unbrittle ice hits harder than water");
    }

    @Test
    void impactDamageIsBoundedForBadInput() {
        assertEquals(0f, WaterProjectileRules.impactDamage(Float.NaN, false, 0f));
        assertEquals(0f, WaterProjectileRules.impactDamage(-3f, true, 0f));
        assertEquals(2.5f, WaterProjectileRules.impactDamage(4f, true, Float.NaN), 1e-6f, "NaN is the most brittle");
        assertEquals(2.5f, WaterProjectileRules.impactDamage(4f, true, 7f), 1e-6f, "clamped to 1");
    }

    @Test
    void biggerMassesShoveHarderAndSweepWiderWithinCaps() {
        assertEquals(0.4f, WaterProjectileRules.knockback(0.4f, 0.5f), 1e-6f, "small never below the base");
        assertEquals(0.8f, WaterProjectileRules.knockback(0.4f, 2f), 1e-6f);
        assertEquals(WaterProjectileRules.MAX_KNOCKBACK, WaterProjectileRules.knockback(1.2f, 4f));
        assertEquals(0.35, WaterProjectileRules.hitRadius(0.35, Float.NaN), 1e-9);
        assertEquals(0.7, WaterProjectileRules.hitRadius(0.35, 2f), 1e-9);
        assertEquals(WaterProjectileRules.MAX_HIT_RADIUS, WaterProjectileRules.hitRadius(1.2, 4f));
        assertEquals(1.5, WaterProjectileRules.splashReach(1f), 1e-9);
        assertEquals(3.0, WaterProjectileRules.splashReach(4f), 1e-9);
    }

    @Test
    void splashIsAFractionOfTheImpact() {
        assertEquals(3.6f, WaterProjectileRules.splashDamage(6f), 1e-6f);
        assertEquals(0f, WaterProjectileRules.splashDamage(-1f));
    }

    @Test
    void snowballChillAddsUpToACeilingAndNeverThaws() {
        assertEquals(60, WaterProjectileRules.snowballChill(0, 140));
        assertEquals(160, WaterProjectileRules.snowballChill(130, 140), "capped at required + 20");
        assertEquals(300, WaterProjectileRules.snowballChill(300, 140), "never lowers an already deeper freeze");
        assertEquals(60, WaterProjectileRules.snowballChill(-5, 140));
    }

    @Test
    void gravityOnlyPullsDown() {
        assertEquals(-0.03, WaterProjectileRules.fall(0.0, 0.03), 1e-12);
        assertEquals(0.5, WaterProjectileRules.fall(0.5, -1.0), 1e-12, "a negative gravity is ignored");
    }
}
