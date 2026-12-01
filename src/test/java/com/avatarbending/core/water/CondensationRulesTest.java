package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CondensationRulesTest {
    @Test
    void theDartsFanSymmetricallyAroundTheAim() {
        assertEquals(3, CondensationRules.DART_COUNT);
        assertEquals(-CondensationRules.DART_SPREAD_DEGREES, CondensationRules.dartYawOffset(0), 1e-6);
        assertEquals(0f, CondensationRules.dartYawOffset(1), 1e-6);
        assertEquals(CondensationRules.DART_SPREAD_DEGREES, CondensationRules.dartYawOffset(2), 1e-6);
        assertEquals(CondensationRules.dartYawOffset(2), CondensationRules.dartYawOffset(99), 1e-6, "clamped");
    }

    @Test
    void aParryKeepsAFractionAndTheSheathCracksAfterThreeBlows() {
        assertEquals(4f, CondensationRules.parried(10f), 1e-6);
        assertEquals(0f, CondensationRules.parried(Float.NaN), 0f);
        assertEquals(0f, CondensationRules.parried(-3f), 0f);
        int left = CondensationRules.GAUNTLET_PARRIES;
        for (int i = 0; i < CondensationRules.GAUNTLET_PARRIES; i++) left = CondensationRules.parriesAfterBlock(left);
        assertEquals(0, left);
        assertEquals(0, CondensationRules.parriesAfterBlock(0), "never negative");
    }

    @Test
    void chillIsCappedJustPastTheFullFreeze() {
        assertEquals(100, CondensationRules.chill(0, 140, 100));
        assertEquals(180, CondensationRules.chill(150, 140, 100), "cap = required + 40");
        assertEquals(6, CondensationRules.chill(-5, 140, 6), "negative current treated as 0");
        assertEquals(10, CondensationRules.chill(10, 140, -50), "a negative add never thaws");
        assertEquals(180, CondensationRules.chill(Integer.MAX_VALUE, 140, Integer.MAX_VALUE), "no overflow");
    }

    @Test
    void theMistNetsAboveVanillaThawSoItFreezesSolid() {
        assertTrue(CondensationRules.MIST_CHILL_PER_TICK > 2, "vanilla thaws 2 freeze ticks a tick outside powder snow");
        int ticks = 0, frozen = 0;
        while (frozen < 140 && ticks < 200) {
            frozen = Math.max(0, CondensationRules.chill(frozen, 140, CondensationRules.MIST_CHILL_PER_TICK) - 2);
            ticks++;
        }
        assertTrue(ticks < CondensationRules.MIST_TICKS, "a creature standing in the mist freezes before it ends, took " + ticks);
    }

    @Test
    void mistAndSteamRadiiGrowWithWaterAndMoonButStayBounded() {
        assertEquals(3.0, CondensationRules.mistRadius(1f), 1e-9);
        assertEquals(3.0, CondensationRules.mistRadius(0.5f), 1e-9, "a weak night never shrinks the mist below its base");
        assertEquals(6.0, CondensationRules.mistRadius(2.5f), 1e-9);
        assertEquals(3.0, CondensationRules.mistRadius(Float.NaN), 1e-9);
        assertEquals(1.5, CondensationRules.steamRadius(0, 1f), 1e-9, "condensation only makes a wisp");
        assertEquals(2.5, CondensationRules.steamRadius(1, 1f), 1e-9);
        assertEquals(4.0, CondensationRules.steamRadius(3, 1f), 1e-9);
        assertEquals(4.0, CondensationRules.steamRadius(9, 1f), 1e-9, "at most three sources boil");
        assertTrue(CondensationRules.steamRadius(3, 2f) <= 6.0);
        assertEquals(CondensationRules.STEAM_TICKS / 2, CondensationRules.steamTicks(0));
        assertEquals(CondensationRules.STEAM_TICKS, CondensationRules.steamTicks(2));
    }
}
