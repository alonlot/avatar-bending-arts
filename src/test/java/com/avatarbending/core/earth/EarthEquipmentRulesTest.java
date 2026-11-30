package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthEquipmentRulesTest {

    @Test
    void frontalMeansWithinSixtyDegreesOfTheLook() {
        assertTrue(EarthEquipmentRules.isFrontal(0, 1, 0, 5), "straight ahead");
        assertTrue(EarthEquipmentRules.isFrontal(0, 1, 2, 3), "about 34 degrees off");
        assertFalse(EarthEquipmentRules.isFrontal(0, 1, 5, 0), "90 degrees off");
        assertFalse(EarthEquipmentRules.isFrontal(0, 1, 0, -5), "behind");
        assertFalse(EarthEquipmentRules.isFrontal(0, 1, 0, 0), "a source on top of the victim has no direction");
    }

    @Test
    void helmetShieldNeedsHelmetSneakFireAndFront() {
        assertEquals(EarthEquipmentRules.HELMET_SHIELD_FACTOR,
                EarthEquipmentRules.helmetShieldFactor(true, true, true, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(false, true, true, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(true, false, true, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(true, true, false, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.helmetShieldFactor(true, true, true, false), 1e-6);
    }

    @Test
    void kyoshiCounterNeedsThreePiecesAFrontalMeleeBlow() {
        EarthEquipmentRules.Counter on = EarthEquipmentRules.kyoshiCounter(3, true, true);
        assertEquals(EarthEquipmentRules.KYOSHI_TAKEN_FACTOR, on.takenFactor(), 1e-6);
        assertEquals(EarthEquipmentRules.KYOSHI_REFLECT_FRACTION, on.reflectFraction(), 1e-6);
        for (EarthEquipmentRules.Counter off : new EarthEquipmentRules.Counter[]{
                EarthEquipmentRules.kyoshiCounter(2, true, true),
                EarthEquipmentRules.kyoshiCounter(4, false, true),
                EarthEquipmentRules.kyoshiCounter(4, true, false)}) {
            assertEquals(1f, off.takenFactor(), 1e-6);
            assertEquals(0f, off.reflectFraction(), 1e-6);
        }
    }

    @Test
    void formationNeedsTwoRaisedShieldsAndOnlyStopsProjectiles() {
        assertEquals(1f, EarthEquipmentRules.formationFactor(1, true), 1e-6);
        assertEquals(EarthEquipmentRules.FORMATION_FACTOR, EarthEquipmentRules.formationFactor(2, true), 1e-6);
        assertEquals(EarthEquipmentRules.FORMATION_FACTOR, EarthEquipmentRules.formationFactor(5, true), 1e-6);
        assertEquals(1f, EarthEquipmentRules.formationFactor(5, false), 1e-6);
    }

    @Test
    void hookSwordsExtendReachOnlyWhenPaired() {
        assertEquals(EarthEquipmentRules.HOOK_SWORD_REACH_BONUS, EarthEquipmentRules.hookSwordReachBonus(true, true), 1e-9);
        assertEquals(0.0, EarthEquipmentRules.hookSwordReachBonus(true, false), 1e-9);
        assertEquals(0.0, EarthEquipmentRules.hookSwordReachBonus(false, true), 1e-9);
    }
}
