package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WaterHeldMassTest {
    @Test
    void everyDrawOnHoldAbilityShowsABuildUpOrAHeldMass() {
        for (String id : WaterChargeVisual.DRAW_ON_HOLD) {
            assertTrue(WaterChargeVisual.optedIn(id) || WaterChargeVisual.heldMass(id), id + " has no held visual");
        }
        for (String id : new String[] {"water_rings", "water_spout", "ice_prison", "ice_breath", "stream_the_water", "water_shield"}) {
            assertTrue(WaterChargeVisual.heldMass("avatarbending:" + id), id);
            assertTrue(WaterChargeVisual.drawsOnHold(id), id);
        }
        assertFalse(WaterChargeVisual.heldMass(null));
        assertFalse(WaterChargeVisual.heldMass("avatarbending:ice_spear"));
    }

    @Test
    void heldMassSetOnlyHoldsDrawOnHoldAbilitiesWithoutABuildUp() {
        for (String id : WaterChargeVisual.HELD_MASS) {
            assertTrue(WaterChargeVisual.DRAW_ON_HOLD.contains(id), id);
            assertFalse(WaterChargeVisual.OPT_IN.contains(id), id);
        }
    }

    @Test
    void massStartsNoEarlierThanTheDrawArrives() {
        int travel = 14;
        assertFalse(WaterChargeVisual.massVisible(WaterChargeVisual.SHOW_AFTER, travel));
        assertFalse(WaterChargeVisual.massVisible(WaterChargeVisual.SHOW_AFTER + travel - 1, travel));
        assertTrue(WaterChargeVisual.massVisible(WaterChargeVisual.SHOW_AFTER + travel, travel));
        assertTrue(WaterChargeVisual.massVisible(200, travel));
        assertFalse(WaterChargeVisual.massVisible(200, 0), "no draw, no mass");
    }

    @Test
    void massStaysBulletSized() {
        assertEquals(WaterChargeVisual.HELD_MASS_MAX_CHARGE, WaterChargeVisual.massCharge(1f), 1e-6);
        assertTrue(WaterChargeVisual.orbSize(WaterChargeVisual.massCharge(1f)) <= 0.6 + 1e-9);
        assertEquals(0f, WaterChargeVisual.massCharge(Float.NaN));
    }
}
