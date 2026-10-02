package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FireScalingTest {
    @Test
    void plantedMasterAtNoonStacksAllThreePassives() {
        float scaled = FireScaling.scale(10f, true, MasteryTier.MASTER, 1f, false);
        assertEquals(10f * 1.25f * 1.3f * 1.25f, scaled, 0.001f);
    }

    @Test
    void eclipseZeroesTheDamageWhateverElseApplies() {
        assertEquals(0f, FireScaling.scale(10f, true, MasteryTier.MASTER, 1f, true), 0.001f);
    }

    @Test
    void sprintingNoviceAtMidnightIsTheWeakestCase() {
        float scaled = FireScaling.scale(10f, false, MasteryTier.NOVICE, -1f, false);
        assertEquals(10f * 0.8f * 0.75f, scaled, 0.001f);
    }

    @Test
    void eachPassiveRaisesDamageIndependently() {
        float base = FireScaling.scale(10f, false, MasteryTier.NOVICE, 0f, false);
        assertTrue(FireScaling.scale(10f, true, MasteryTier.NOVICE, 0f, false) > base, "planted");
        assertTrue(FireScaling.scale(10f, false, MasteryTier.MASTER, 0f, false) > base, "blue fire");
        assertTrue(FireScaling.scale(10f, false, MasteryTier.NOVICE, 1f, false) > base, "sun");
    }

    @Test
    void sunriseNoviceHasOnlyTheFormFactor() {
        assertEquals(10f * FirePassives.PLANTED_FORM_BONUS,
                FireScaling.scale(10f, true, MasteryTier.NOVICE, 0f, false), 0.001f);
    }

    @Test
    void zeroBaseStaysZero() {
        assertEquals(0f, FireScaling.scale(0f, true, MasteryTier.MASTER, 1f, false), 0f);
    }
}
