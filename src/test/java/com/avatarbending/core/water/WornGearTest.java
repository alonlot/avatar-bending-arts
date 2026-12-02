package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WornGearTest {
    @Test
    void aSkinIsCarriedInTheHotbarOrTheOffhandOnly() {
        for (int slot = 0; slot < 9; slot++) assertTrue(WornGear.isSkinCarrySlot(slot), "hotbar " + slot);
        assertTrue(WornGear.isSkinCarrySlot(WornGear.OFFHAND_SLOT));
        assertFalse(WornGear.isSkinCarrySlot(9), "main inventory is a pack, not a belt");
        assertFalse(WornGear.isSkinCarrySlot(36), "armour slot");
        assertFalse(WornGear.isSkinCarrySlot(-1));
    }

    @Test
    void pendantsAreWornFromAnywhereInTheCarriedInventoryButNotArmourSlots() {
        assertTrue(WornGear.isPendantSlot(0));
        assertTrue(WornGear.isPendantSlot(35));
        assertTrue(WornGear.isPendantSlot(WornGear.OFFHAND_SLOT));
        assertFalse(WornGear.isPendantSlot(36));
        assertFalse(WornGear.isPendantSlot(39));
    }

    @Test
    void theHipSkinIsHiddenWhileASkinIsHeldInTheMainHand() {
        int carried = WornGear.skinBits(true, true);
        assertTrue(WornGear.showHipSkin(carried, false));
        assertFalse(WornGear.showHipSkin(carried, true), "the held one is drawn in the hand, never twice");
        assertFalse(WornGear.showHipSkin(0, false), "no skin carried, none drawn");
    }

    @Test
    void skinBitsSayFullOnlyWhenTheSkinHoldsWater() {
        assertEquals(0, WornGear.skinBits(false, true));
        assertEquals(WornGear.SKIN, WornGear.skinBits(true, false));
        assertEquals(WornGear.SKIN | WornGear.SKIN_FULL, WornGear.skinBits(true, true));
    }

    @Test
    void pendantBitsAreIndependentAndSanitised() {
        int mask = WornGear.NECKLACE | WornGear.ARMBAND;
        assertTrue(WornGear.showNecklace(mask));
        assertTrue(WornGear.showArmband(mask));
        assertFalse(WornGear.showNecklace(WornGear.ARMBAND));
        assertFalse(WornGear.showArmband(WornGear.NECKLACE));
        assertEquals(WornGear.SKIN, WornGear.sanitize(0xF1), "unknown bits from the wire are dropped");
    }
}
