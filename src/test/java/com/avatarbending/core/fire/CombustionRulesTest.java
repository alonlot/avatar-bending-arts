package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CombustionRulesTest {

    // Red if: a charging caster that is hit or has the head in water does not misfire, or anything misfires outside a charge.
    @Test
    void misfireTruthTable() {
        for (int bits = 0; bits < 8; bits++) {
            boolean charging = (bits & 1) != 0, hurt = (bits & 2) != 0, water = (bits & 4) != 0;
            assertEquals(charging && (hurt || water), CombustionRules.misfires(charging, hurt, water), "bits " + bits);
        }
    }

    // Red if: a tap or a short hold fires the main blast, or the full hold does not.
    @Test
    void chargeThresholds() {
        assertFalse(CombustionRules.mainCharged(CombustionRules.MIN_CHARGE_TICKS - 1));
        assertTrue(CombustionRules.mainCharged(CombustionRules.MIN_CHARGE_TICKS));
        assertFalse(CombustionRules.sparkCharged(CombustionRules.SPARK_MIN_CHARGE_TICKS - 1));
        assertTrue(CombustionRules.sparkCharged(CombustionRules.SPARK_MIN_CHARGE_TICKS));
        assertTrue(CombustionRules.SPARK_MIN_CHARGE_TICKS < CombustionRules.MIN_CHARGE_TICKS);
        assertTrue(CombustionRules.MIN_CHARGE_TICKS <= CombustionRules.FULL_CHARGE_TICKS);
        assertEquals(0.4f, CombustionRules.glow(6), 1e-6);
        assertEquals(1f, CombustionRules.glow(99));
        assertEquals(12, CombustionRules.ticksOf(12 / 30f, 30));
    }

    // Red if: the damage curve is not full at the centre, falling, and zero outside the radius.
    @Test
    void damageFalloff() {
        float c = CombustionRules.DAMAGE;
        assertEquals(c, CombustionRules.damageAt(0, CombustionRules.RADIUS, c), 1e-4);
        float mid = CombustionRules.damageAt(1.75, CombustionRules.RADIUS, c);
        float edge = CombustionRules.damageAt(3.49, CombustionRules.RADIUS, c);
        assertTrue(mid < c && mid > edge);
        assertEquals(c * CombustionRules.EDGE_DAMAGE_SHARE, edge, 0.2f);
        assertEquals(0f, CombustionRules.damageAt(3.5, CombustionRules.RADIUS, c));
        assertEquals(0.0, CombustionRules.knockbackAt(4, 3.5, 1.6));
        assertEquals(1.6, CombustionRules.knockbackAt(0, 3.5, 1.6), 1e-9);
    }

    // Red if: the blast, spark and misfire stop being ordered as the design says.
    @Test
    void numbersAreOrdered() {
        assertTrue(CombustionRules.SPARK_RADIUS < CombustionRules.MISFIRE_RADIUS);
        assertTrue(CombustionRules.MISFIRE_RADIUS < CombustionRules.RADIUS);
        assertTrue(CombustionRules.SPARK_DAMAGE < CombustionRules.DAMAGE);
        assertEquals(CombustionRules.DAMAGE / 3f, CombustionRules.MISFIRE_DAMAGE, 1e-6);
        assertTrue(CombustionRules.SPARK_COOLDOWN_TICKS < CombustionRules.COOLDOWN_TICKS);
        assertEquals(CombustionRules.COOLDOWN_TICKS, CombustionRules.MISFIRE_COOLDOWN_TICKS);
        assertEquals(40.0, CombustionRules.MAX_RANGE);
        assertEquals(3, CombustionRules.STRIKE_TICKS);
    }
}
