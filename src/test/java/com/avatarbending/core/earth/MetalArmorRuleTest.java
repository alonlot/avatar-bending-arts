package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalArmorRuleTest {
    @Test
    void meteoriteMetalCountsDouble() {
        assertEquals(8, MetalArmorRule.points(2, 1));
        assertEquals(4, MetalArmorRule.points(0, 1));
        assertEquals(2, MetalArmorRule.points(1, 0));
    }

    @Test
    void armorIsCappedAndNeverNegative() {
        assertEquals(8, MetalArmorRule.points(64, 64));
        assertEquals(0, MetalArmorRule.points(0, 0));
        assertEquals(0, MetalArmorRule.points(-3, -1));
        assertEquals(8, MetalArmorRule.points(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(0.4f, MetalArmorRule.knockbackResistance(8), 1e-6);
        assertEquals(0.4f, MetalArmorRule.knockbackResistance(80), 1e-6);
    }

    @Test
    void platesAreHiddenUntilTheShardsArriveThenClapOnWithOvershoot() {
        assertEquals(0f, MetalArmorRule.plateScale(0f), 0f);
        assertEquals(0f, MetalArmorRule.plateScale(MetalArmorRule.ASSEMBLE_TICKS), 0f);
        float rising = MetalArmorRule.plateScale(MetalArmorRule.ASSEMBLE_TICKS + 1.5f);
        assertTrue(rising > 0f && rising < 1f);
        float peak = MetalArmorRule.plateScale(MetalArmorRule.ASSEMBLE_TICKS + 3f);
        assertTrue(peak > 1.1f && peak < 1.2f, "overshoot " + peak);
        assertEquals(1f, MetalArmorRule.plateScale(MetalArmorRule.ASSEMBLE_TICKS + 20f), 1e-6);
        assertEquals(1f, MetalArmorRule.plateScale(1200f), 1e-6);
    }
}
