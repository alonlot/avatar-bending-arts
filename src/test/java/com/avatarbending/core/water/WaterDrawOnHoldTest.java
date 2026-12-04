package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterDrawOnHoldTest {
    @Test
    void everyHeldMoveThatTakesWaterStartsItsStreamWithTheHold() {
        for (String id : new String[] {"water_whip", "water_bullet", "water_rings", "water_spout", "ice_prison",
                "ice_breath", "stream_the_water", "water_shield"}) {
            assertTrue(WaterChargeVisual.drawsOnHold(id), id);
            assertTrue(WaterChargeVisual.drawsOnHold("avatarbending:" + id), id);
        }
    }

    @Test
    void movesWithNoWaterToTakeAtTheHoldDoNotDrawOnHold() {
        assertFalse(WaterChargeVisual.drawsOnHold("ice_spear"), "its hold is the spike");
        assertFalse(WaterChargeVisual.drawsOnHold("ice_claws"));
        assertFalse(WaterChargeVisual.drawsOnHold(null));
    }

    @Test
    void theHeldDrawStartsWhenTheHoldShowsAndIsLongerThanACastDraw() {
        assertTrue(WaterChargeVisual.visible(WaterChargeVisual.SHOW_AFTER));
        assertTrue(SourceDrawRules.isHeldDraw(SourceDrawRules.chargeTravelTicks(4)));
        assertFalse(SourceDrawRules.isHeldDraw(SourceDrawRules.travelTicks(4)));
    }
}
