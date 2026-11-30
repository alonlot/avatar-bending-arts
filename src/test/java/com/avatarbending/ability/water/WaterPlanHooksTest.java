package com.avatarbending.ability.water;

import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Fix batch I1: the default water-skin seam reads and spends charges from the stack's NBT. */
class WaterPlanHooksTest {
    private static final int MAX = WaterPlanHooks.DEFAULT_MAX_SKIN_CHARGES;

    private static CompoundTag charges(int n) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(WaterPlanHooks.CHARGES_TAG, n);
        return tag;
    }

    @Test
    void aMissingTagOrKeyHoldsNoWater() {
        assertEquals(0, WaterPlanHooks.chargesIn(null, MAX));
        assertEquals(0, WaterPlanHooks.chargesIn(new CompoundTag(), MAX));
    }

    @Test
    void chargesAreReadAndClampedToTheSkinsCapacity() {
        assertEquals(3, WaterPlanHooks.chargesIn(charges(3), MAX));
        assertEquals(0, WaterPlanHooks.chargesIn(charges(-5), MAX), "a corrupt negative count is empty");
        assertEquals(MAX, WaterPlanHooks.chargesIn(charges(1_000_000), MAX), "a hand-edited count cannot mint water");
    }

    @Test
    void consumingTakesExactlyWhatIsThereAndNeverGoesNegative() {
        CompoundTag tag = charges(2);
        assertTrue(WaterPlanHooks.consumeFrom(tag, 1, MAX));
        assertEquals(1, WaterPlanHooks.chargesIn(tag, MAX));
        assertTrue(WaterPlanHooks.consumeFrom(tag, 1, MAX));
        assertEquals(0, WaterPlanHooks.chargesIn(tag, MAX));
        assertFalse(WaterPlanHooks.consumeFrom(tag, 1, MAX), "an empty skin gives nothing");
        assertEquals(0, WaterPlanHooks.chargesIn(tag, MAX));
        assertFalse(WaterPlanHooks.consumeFrom(charges(1), 2, MAX), "asking for more than is there takes nothing");
        assertFalse(WaterPlanHooks.consumeFrom(null, 1, MAX));
        assertFalse(WaterPlanHooks.consumeFrom(charges(3), 0, MAX), "a non-positive amount is not a consume");
    }

    @Test
    void fillingStopsAtCapacityAndReportsWhatWasAdded() {
        CompoundTag tag = charges(MAX - 2);
        assertEquals(2, WaterPlanHooks.fillInto(tag, 5, MAX));
        assertEquals(MAX, WaterPlanHooks.chargesIn(tag, MAX));
        assertEquals(0, WaterPlanHooks.fillInto(tag, Integer.MAX_VALUE, MAX), "no overflow at the cap");
        assertEquals(0, WaterPlanHooks.fillInto(new CompoundTag(), -3, MAX));
    }

    @Test
    void theDefaultSkinHookIsTheNbtSkin() {
        assertTrue(WaterPlanHooks.skin() instanceof WaterPlanHooks.NbtSkin,
                "with no Plan B hook installed the skin is read from NBT, not 'always empty'");
        assertEquals(MAX, WaterPlanHooks.skin().maxCharges());
    }
}
