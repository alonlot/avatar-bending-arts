package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthArmorRuleTest {
    @Test
    void armorTakesAQuarterOfFire() {
        assertEquals(2f, EarthArmorRule.fireTaken(8f), 1e-6);
        assertEquals(0f, EarthArmorRule.fireTaken(Float.NaN), 1e-6);
        assertEquals(0f, EarthArmorRule.fireTaken(-4f), 1e-6);
    }

    @Test
    void integrityDropsByWhatTheArmorAbsorbed() {
        assertEquals(18f, EarthArmorRule.integrityAfter(24f, 8f), 1e-6, "8 fire: 2 taken, 6 absorbed");
        assertEquals(0f, EarthArmorRule.integrityAfter(3f, 100f), 1e-6, "never below zero");
        assertEquals(24f, EarthArmorRule.integrityAfter(24f, Float.NaN), 1e-6);
    }

    @Test
    void meteorDamageGrowsWithTheDropAndIsCapped() {
        assertEquals(8f, EarthArmorRule.meteorDamage(4f, 1f), 1e-6);
        assertEquals(20f, EarthArmorRule.meteorDamage(400f, 1f), 1e-6);
        assertEquals(16f, EarthArmorRule.meteorDamage(4f, 2f), 1e-6, "neutral jing doubles it");
        assertEquals(6f, EarthArmorRule.meteorDamage(Float.NaN, 1f), 1e-6);
    }

    @Test
    void theClipsReachLessOnceThePlatesHaveSettled() {
        assertEquals(1f, EarthArmorRule.rangeScale(0), 1e-6, "the assembly clip plays at full range");
        assertEquals(1f, EarthArmorRule.rangeScale(EarthArmorRule.RANGE_DELAY_TICKS), 1e-6);
        assertEquals(EarthArmorRule.RANGE_WHILE_ARMOURED, EarthArmorRule.rangeScale(200), 1e-6);
        float mid = EarthArmorRule.rangeScale(EarthArmorRule.RANGE_DELAY_TICKS + 5);
        assertTrue(mid < 1f && mid > EarthArmorRule.RANGE_WHILE_ARMOURED, "eased in: " + mid);
    }

    @Test
    void platesAppearOnTheClapAndOvershootBeforeSettling() {
        assertEquals(0f, EarthArmorRule.plateScale(0f), 1e-6);
        assertEquals(0f, EarthArmorRule.plateScale(EarthArmorRule.ASSEMBLE_TICKS), 1e-6);
        assertTrue(EarthArmorRule.plateScale(EarthArmorRule.ASSEMBLE_TICKS + 4) > 1f, "overshoots when they clap on");
        assertEquals(1f, EarthArmorRule.plateScale(100f), 1e-6);
    }

    @Test
    void aTunnelCastFromOpenGroundDivesAndOtherwiseFollowsTheLook() {
        double[] dive = EarthArmorRule.heading(0, 0.05, 1, true, false);
        assertTrue(dive[1] < -0.7, "a level look still dives into the floor, was " + dive[1]);
        assertTrue(dive[2] > 0.5 && Math.abs(dive[0]) < 1e-9, "and keeps going the way the bender faces");
        double[] steep = EarthArmorRule.heading(0, -0.95, 0.3, true, false);
        assertEquals(-0.95 / Math.sqrt(0.95 * 0.95 + 0.09), steep[1], 1e-9, "a look already steeply down is followed as it is");
        double[] cruise = EarthArmorRule.heading(0, 0.3, 1, false, false);
        assertTrue(cruise[1] > 0.2, "cruising follows the look, up or down");
        double[] climb = EarthArmorRule.heading(3, -0.5, 4, false, true);
        assertEquals(EarthArmorRule.CLIMB_UP, climb[1], 1e-9);
        assertEquals(0.8 * 0.6, climb[2], 1e-9, "along the way the bender faces");
        assertEquals(0.0, EarthArmorRule.heading(0, 0, 0, false, false)[1], 1e-9);
    }
}
