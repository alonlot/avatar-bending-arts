package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterPassivesTest {
    @Test
    void armBindingAllowsOnlyLowerBodyAndBreath() {
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip_kick"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled_ramp"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_sled_mist_step"));
        assertTrue(WaterPassives.allowedWhileArmsBound("ice_breath"));
        assertTrue(WaterPassives.allowedWhileArmsBound("avatarbending:ice_breath_steam"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:water_whip_ice"));
        assertFalse(WaterPassives.allowedWhileArmsBound("avatarbending:bloodbending"));
        assertFalse(WaterPassives.allowedWhileArmsBound(null));
    }

    @Test
    void conductivityAmplifiesOnlyLiquid() {
        assertEquals(1.75f, WaterPassives.conductivityMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.conductivityMultiplier(false), 1e-6f);
    }

    @Test
    void emotionalStateKicksInBelowThirtyPercent() {
        assertEquals(1.0f, WaterPassives.emotionalScale(1.0f), 1e-6f);
        assertEquals(1.0f, WaterPassives.emotionalScale(0.3f), 1e-6f);
        assertEquals(1.25f, WaterPassives.emotionalScale(0.15f), 1e-5f);
        assertEquals(1.5f, WaterPassives.emotionalScale(0.0f), 1e-6f);
        assertEquals(0f, WaterPassives.emotionalAccuracyPenalty(0.5f), 1e-6f);
        assertEquals(6f, WaterPassives.emotionalAccuracyPenalty(0.15f), 1e-4f);
        assertEquals(12f, WaterPassives.emotionalAccuracyPenalty(0.0f), 1e-6f);
    }

    @Test
    void emotionalStateIgnoresGarbageHealth() {
        assertEquals(1.0f, WaterPassives.emotionalScale(Float.NaN), 1e-6f);
        assertEquals(1.5f, WaterPassives.emotionalScale(-3f), 1e-6f);
        assertEquals(0f, WaterPassives.emotionalAccuracyPenalty(Float.NaN), 1e-6f);
    }

    @Test
    void healersTouchNeedsWaterAndCalm() {
        assertEquals(0.25f, WaterPassives.healersTouchRegenPerSecond(true, false), 1e-6f);
        assertEquals(0f, WaterPassives.healersTouchRegenPerSecond(true, true), 1e-6f);
        assertEquals(0f, WaterPassives.healersTouchRegenPerSecond(false, false), 1e-6f);
    }

    @Test
    void consumeBonusNeedsANearbyWaterBender() {
        assertEquals(1.0f, WaterPassives.consumeHealBonus(true), 1e-6f);
        assertEquals(0f, WaterPassives.consumeHealBonus(false), 1e-6f);
    }

    @Test
    void pushPullWindowMakesTheCounterCheaperAndHarder() {
        assertEquals(60, WaterPassives.PUSH_PULL_WINDOW_TICKS);
        assertEquals(0.6f, WaterPassives.pushPullCostMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.pushPullCostMultiplier(false), 1e-6f);
        assertEquals(1.4f, WaterPassives.pushPullDamageMultiplier(true), 1e-6f);
        assertEquals(1.0f, WaterPassives.pushPullDamageMultiplier(false), 1e-6f);
    }
}
