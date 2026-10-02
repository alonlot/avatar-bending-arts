package com.avatarbending.core.fire;

import com.avatarbending.core.BenderState;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.VfxRamp;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FirePassivesTest {
    @Test
    void plantedFormHitsHarderThanSprinting() {
        assertTrue(FirePassives.formMultiplier(true) > FirePassives.formMultiplier(false));
    }

    @Test
    void aMasterWithoutTheOptInGetsOrangeFireAndNoBonus() {
        assertFalse(FirePassives.usesBlueFire(MasteryTier.MASTER, false));
        assertEquals(VfxRamp.FIRE, FirePassives.rampFor(MasteryTier.MASTER, false));
    }

    @Test
    void aMasterWithTheOptInGetsBlueFire() {
        assertTrue(FirePassives.usesBlueFire(MasteryTier.MASTER, true));
        assertEquals(VfxRamp.BLUE_FIRE, FirePassives.rampFor(MasteryTier.MASTER, true));
    }

    @Test
    void lowerTiersStayOrangeEvenWithTheFlagSet() {
        for (MasteryTier tier : MasteryTier.values()) {
            if (tier == MasteryTier.MASTER) continue;
            assertFalse(FirePassives.usesBlueFire(tier, true), tier + " must not get blue fire");
            assertEquals(VfxRamp.FIRE, FirePassives.rampFor(tier, true), tier + " must stay orange");
            assertEquals(FirePassives.PLANTED_FORM_BONUS,
                    FirePassives.totalDamageMultiplier(true, FirePassives.usesBlueFire(tier, true)), 0.001f);
        }
    }

    @Test
    void theStateOverloadsAgreeWithTheTierAndFlagRule() {
        BenderState state = new BenderState();
        state.forceElement(Element.FIRE);
        state.setTier(MasteryTier.MASTER);
        assertFalse(FirePassives.usesBlueFire(state));
        assertEquals(VfxRamp.FIRE, FirePassives.rampFor(state));
        state.setBlueFireEnabled(true);
        assertTrue(FirePassives.usesBlueFire(state));
        assertEquals(VfxRamp.BLUE_FIRE, FirePassives.rampFor(state));
        state.setTier(MasteryTier.ADEPT);
        assertFalse(FirePassives.usesBlueFire(state));
        assertEquals(VfxRamp.FIRE, FirePassives.rampFor(state));
    }

    @Test
    void onlyAMasterFirebenderMayToggleBlueFire() {
        assertTrue(FirePassives.canToggleBlueFire(Element.FIRE, MasteryTier.MASTER));
        assertFalse(FirePassives.canToggleBlueFire(Element.FIRE, MasteryTier.ADEPT));
        assertFalse(FirePassives.canToggleBlueFire(Element.FIRE, MasteryTier.NOVICE));
        assertFalse(FirePassives.canToggleBlueFire(Element.WATER, MasteryTier.MASTER));
        assertFalse(FirePassives.canToggleBlueFire(Element.NONE, MasteryTier.MASTER));
    }

    @Test
    void totalMultiplierStacksFormAndBlueFire() {
        float plantedBlue = FirePassives.totalDamageMultiplier(true,
                FirePassives.usesBlueFire(MasteryTier.MASTER, true));
        assertEquals(FirePassives.PLANTED_FORM_BONUS * FirePassives.BLUE_FIRE_BONUS, plantedBlue, 0.001f);
    }

    @Test
    void anOrangeMasterGetsNoBlueFireBonus() {
        float plantedOrangeMaster = FirePassives.totalDamageMultiplier(true,
                FirePassives.usesBlueFire(MasteryTier.MASTER, false));
        assertEquals(FirePassives.PLANTED_FORM_BONUS, plantedOrangeMaster, 0.001f);
    }

    @Test
    void sprintingBlueMasterGetsTheBonusButNotTheFormBonus() {
        float sprinting = FirePassives.totalDamageMultiplier(false,
                FirePassives.usesBlueFire(MasteryTier.MASTER, true));
        assertEquals(FirePassives.SPRINTING_FORM_PENALTY * FirePassives.BLUE_FIRE_BONUS, sprinting, 0.001f);
    }
}
