package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Water spec row 14: the watery glove, ally healing (D5), hands in water, spirit water. */
class HealingRulesTest {
    @Test
    void aFullHoldChannelsLongerThanATap() {
        assertEquals(HealingRules.MIN_CHANNEL_TICKS, HealingRules.channelTicks(0f));
        assertEquals(HealingRules.MAX_CHANNEL_TICKS, HealingRules.channelTicks(1f));
        assertEquals(HealingRules.MAX_CHANNEL_TICKS, HealingRules.channelTicks(7f), "charge is clamped");
        assertEquals(HealingRules.MIN_CHANNEL_TICKS, HealingRules.channelTicks(Float.NaN));
    }

    @Test
    void pulsesStartAtOnceThenEveryPulsePeriod() {
        assertEquals(1, HealingRules.pulses(1));
        assertEquals(3, HealingRules.pulses(30), "ticks 0, 10, 20");
        assertEquals(9, HealingRules.pulses(90));
        assertTrue(HealingRules.pulseDue(0));
        assertFalse(HealingRules.pulseDue(5));
        assertTrue(HealingRules.pulseDue(HealingRules.PULSE_TICKS));
        assertFalse(HealingRules.pulseDue(-10));
    }

    @Test
    void thePulsesAddUpToTheWholeChannel() {
        float total = HealingRules.total(false, 1f, false, false, 1f);
        int n = HealingRules.pulses(HealingRules.channelTicks(1f));
        assertEquals(total, HealingRules.perPulse(total, n) * n, 1e-4);
        assertEquals(0f, HealingRules.perPulse(5f, 0));
    }

    @Test
    void waterAndSpiritWaterHealMoreAndAllyHealingIsStronger() {
        float dry = HealingRules.total(false, 0.5f, false, false, 1f);
        float wet = HealingRules.total(false, 0.5f, true, false, 1f);
        float spirit = HealingRules.total(false, 0.5f, false, true, 1f);
        assertEquals(dry * HealingRules.IN_WATER_MULTIPLIER, wet, 1e-4, "both hands submerged");
        assertEquals(dry * HealingRules.SPIRIT_WATER_MULTIPLIER, spirit, 1e-4, "Spirit Oasis water");
        assertTrue(HealingRules.total(true, 0.5f, false, false, 1f) > dry);
        assertTrue(HealingRules.total(false, 1f, false, false, 1f) > HealingRules.total(false, 0f, false, false, 1f));
        assertTrue(HealingRules.total(false, 1f, false, false, 2f) > HealingRules.total(false, 1f, false, false, 1f),
                "the full moon strengthens it");
    }

    @Test
    void neverHealsAHostile() {
        assertTrue(HealingRules.mayHeal(false));
        assertFalse(HealingRules.mayHeal(true));
    }
}
