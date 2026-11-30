package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpiritOasisRulesTest {

    private static final long FULL_MOON_NIGHT = 8 * 24000L + 14000L;   // day 8: moon phase 0
    private static final long HALF_MOON_NIGHT = 2 * 24000L + 14000L;   // day 2: moon phase 2
    private static final long FULL_MOON_NOON = 8 * 24000L + 6000L;

    @Test
    void offeringsNeedAFullMoonNight() {
        assertTrue(SpiritOasisRules.acceptsOffering(FULL_MOON_NIGHT));
        assertFalse(SpiritOasisRules.acceptsOffering(HALF_MOON_NIGHT));
        assertFalse(SpiritOasisRules.acceptsOffering(FULL_MOON_NOON));
    }

    @Test
    void theRiteArmsOnlyForAHealerWhoIsNotABloodbender() {
        assertEquals(SpiritOasisRules.RiteVerdict.ARMED, SpiritOasisRules.riteVerdict(true, false, true, false));
        assertEquals(SpiritOasisRules.RiteVerdict.NOT_WATER, SpiritOasisRules.riteVerdict(false, false, true, false));
        assertEquals(SpiritOasisRules.RiteVerdict.BLOODBENDER, SpiritOasisRules.riteVerdict(true, true, true, false));
        assertEquals(SpiritOasisRules.RiteVerdict.NEEDS_HEALING, SpiritOasisRules.riteVerdict(true, false, false, false));
        assertEquals(SpiritOasisRules.RiteVerdict.ALREADY_MASTERED, SpiritOasisRules.riteVerdict(true, false, true, true));
    }

    @Test
    void theBlessingAndTheRiteAreTimeBounded() {
        assertEquals(1000L + SpiritOasisRules.BLESSING_TICKS, SpiritOasisRules.blessingUntil(1000L));
        assertEquals(9000L, SpiritOasisRules.ticksUntilDawn(FULL_MOON_NIGHT));
        assertEquals(0L, SpiritOasisRules.ticksUntilDawn(FULL_MOON_NOON));
    }
}
