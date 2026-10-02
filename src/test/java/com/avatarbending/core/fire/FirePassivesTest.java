package com.avatarbending.core.fire;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FirePassivesTest {
    @Test
    void plantedFormHitsHarderThanSprinting() {
        assertTrue(FirePassives.formMultiplier(true) > FirePassives.formMultiplier(false));
    }

    @Test
    void blueFireIsMasterOnly() {
        assertFalse(FirePassives.blueFireUnlocked(MasteryTier.NOVICE));
        assertFalse(FirePassives.blueFireUnlocked(MasteryTier.ADEPT));
        assertTrue(FirePassives.blueFireUnlocked(MasteryTier.MASTER));
    }

    @Test
    void totalMultiplierStacksFormAndBlueFire() {
        float plantedMaster = FirePassives.totalDamageMultiplier(true, MasteryTier.MASTER);
        float expected = FirePassives.PLANTED_FORM_BONUS * FirePassives.BLUE_FIRE_BONUS;
        assertEquals(expected, plantedMaster, 0.001f);
    }

    @Test
    void totalMultiplierSkipsBlueFireBelowMaster() {
        float plantedAdept = FirePassives.totalDamageMultiplier(true, MasteryTier.ADEPT);
        assertEquals(FirePassives.PLANTED_FORM_BONUS, plantedAdept, 0.001f);
    }

    @Test
    void sprintingMasterStillGetsBlueFireButNotTheFormBonus() {
        float sprintingMaster = FirePassives.totalDamageMultiplier(false, MasteryTier.MASTER);
        assertEquals(FirePassives.SPRINTING_FORM_PENALTY * FirePassives.BLUE_FIRE_BONUS,
                sprintingMaster, 0.001f);
    }
}
