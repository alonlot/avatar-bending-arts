package com.avatarbending.ability.air;

import com.avatarbending.item.air.BisonWhistleItem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 16: Breath of Wind (spec ability 8) - the family and its jet/gale split. */
class BreathOfWindDefinitionTest {

    @Test
    void breathOfWindIsAFamilyOfThree() {
        AirFamilyAssert.assertFamily(BreathOfWind.ID, BreathOfWind.AMPLIFY, BreathOfWind.TWISTING);
    }

    @Test
    void anAmplifiedWhistleCarriesTwiceItsRangeWithinTheWhistlesOwnCap() {
        assertEquals(2 * BisonWhistleItem.CALL_RANGE, BreathOfWind.WHISTLE_RANGE, 1e-9);
        assertTrue(BreathOfWind.WHISTLE_RANGE <= BisonWhistleItem.MAX_CALL_RANGE, "blow() would silently cut it");
    }

    @Test
    void aTapIsTheJetAndOnlyARealHoldIsTheGale() {
        assertFalse(BreathOfWind.isGale(0f));
        assertFalse(BreathOfWind.isGale(Math.nextDown(BreathOfWind.GALE_AT)));
        assertTrue(BreathOfWind.isGale(BreathOfWind.GALE_AT));
        assertTrue(BreathOfWind.GALE_AT > 0f && BreathOfWind.GALE_AT < 1f);
    }

    @Test
    void theJetIsANeedleAndTheGaleIsWide() {
        assertTrue(BreathOfWind.JET_HALF_ANGLE <= 5f, "precise enough to strike one candle among many");
        assertTrue(BreathOfWind.GALE_HALF_ANGLE >= 6 * BreathOfWind.JET_HALF_ANGLE);
        assertTrue(BreathOfWind.GALE_TICKS > BreathOfWind.JET_TICKS, "the gale is the longer exhale");
    }
}
