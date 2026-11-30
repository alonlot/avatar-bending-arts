package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Water spec row 15: seize, Huu's vine construct, drain. */
class PlantbendingRulesTest {
    @Test
    void bindLengthGrowsWithTheCharge() {
        assertEquals(PlantbendingRules.BIND_MIN_TICKS, PlantbendingRules.bindTicks(0f));
        assertEquals(PlantbendingRules.BIND_MAX_TICKS, PlantbendingRules.bindTicks(1f));
        assertEquals(PlantbendingRules.BIND_MIN_TICKS, PlantbendingRules.bindTicks(-3f));
    }

    @Test
    void aThicketBindsHarderThanOneLeafAndNoPlantsBindNothing() {
        assertEquals(-1, PlantbendingRules.bindAmplifier(0));
        assertEquals(2, PlantbendingRules.bindAmplifier(1));
        assertTrue(PlantbendingRules.bindAmplifier(6) > PlantbendingRules.bindAmplifier(2));
        assertEquals(5, PlantbendingRules.bindAmplifier(40), "capped");
    }

    @Test
    void drainYieldsAboutOneChargePerThreePlants() {
        assertEquals(0, PlantbendingRules.waterFromPlants(0));
        assertEquals(1, PlantbendingRules.waterFromPlants(1));
        assertEquals(1, PlantbendingRules.waterFromPlants(5));
        assertEquals(4, PlantbendingRules.waterFromPlants(PlantbendingRules.DRAIN_CAP));
    }

    @Test
    void theVineConstructLivesLongerOnAFullHold() {
        assertEquals(PlantbendingRules.VINE_FULL_LIFE_TICKS, PlantbendingRules.vineLifeTicks(1f));
        assertEquals(PlantbendingRules.VINE_FULL_LIFE_TICKS / 2, PlantbendingRules.vineLifeTicks(0f));
    }
}
