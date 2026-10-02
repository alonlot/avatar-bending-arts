package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.earth.EarthChiConditions.*;
import static org.junit.jupiter.api.Assertions.*;

class EarthChiConditionsTest {
    private static final float EPS = 1e-5f;

    private static EarthGround shod(GroundKind k) {
        return new EarthGround(k, false, false, false, false, false, false, false);
    }

    private static EarthGround barefoot(GroundKind k) {
        return new EarthGround(k, true, false, false, false, false, false, false);
    }

    @Test
    void bendableGroundIsTheBaseline() {
        assertEquals(BENDABLE_GROUND, regenMultiplier(shod(GroundKind.NATURAL)), EPS);
        assertEquals(RANGE_BENDABLE, rangeMultiplier(shod(GroundKind.NATURAL)), EPS);
    }

    @Test
    void sandIsImpreciseNotWeak() {
        assertEquals(regenMultiplier(shod(GroundKind.NATURAL)), regenMultiplier(shod(GroundKind.SAND)), EPS);
    }

    @Test
    void woodWoolGlassIceAndMetalAreReduced() {
        for (GroundKind k : new GroundKind[]{GroundKind.WOOD, GroundKind.WOOL, GroundKind.GLASS, GroundKind.ICE, GroundKind.METAL}) {
            assertEquals(REDUCED_GROUND, regenMultiplier(shod(k)), EPS, k.name());
            assertEquals(RANGE_REDUCED, rangeMultiplier(shod(k)), EPS, k.name());
            assertTrue(regenMultiplier(shod(k)) < regenMultiplier(shod(GroundKind.NATURAL)), k.name());
        }
    }

    @Test
    void airborneIsHeavilyReducedAndWaterIsWeaker() {
        assertEquals(AIRBORNE, regenMultiplier(shod(GroundKind.AIR)), EPS);
        assertEquals(OVER_WATER, regenMultiplier(shod(GroundKind.WATER)), EPS);
        assertTrue(AIRBORNE < OVER_WATER && OVER_WATER < REDUCED_GROUND);
        assertEquals(RANGE_AIRBORNE, rangeMultiplier(shod(GroundKind.AIR)), EPS);
    }

    @Test
    void bareFeetBonusOnlyCountsOnBendableGround() {
        assertEquals(BENDABLE_GROUND + BAREFOOT_BONUS, regenMultiplier(barefoot(GroundKind.NATURAL)), EPS);
        assertEquals(RANGE_BENDABLE + RANGE_BAREFOOT_BONUS, rangeMultiplier(barefoot(GroundKind.NATURAL)), EPS);
        assertEquals(REDUCED_GROUND, regenMultiplier(barefoot(GroundKind.WOOD)), EPS);
        assertEquals(AIRBORNE, regenMultiplier(barefoot(GroundKind.AIR)), EPS);
    }

    @Test
    void palmContactCountsForChiButNotRange() {
        EarthGround palm = new EarthGround(GroundKind.NATURAL, false, false, false, false, false, false, false, true);
        assertEquals(regenMultiplier(barefoot(GroundKind.NATURAL)), regenMultiplier(palm), EPS);
        assertEquals(RANGE_BENDABLE, rangeMultiplier(palm), EPS);
    }

    @Test
    void springStoneBiomeAndUndergroundAddUp() {
        EarthGround all = new EarthGround(GroundKind.NATURAL, true, true, true, true, false, false, false);
        float expected = BENDABLE_GROUND + BAREFOOT_BONUS + SPRING_BONUS + STONE_BIOME_BONUS + UNDERGROUND_BONUS;
        assertEquals(expected, regenMultiplier(all), EPS);
        assertTrue(regenMultiplier(all) <= MAX_MULTIPLIER);
        EarthGround spring = new EarthGround(GroundKind.NATURAL, false, false, false, true, false, false, false);
        assertEquals(BENDABLE_GROUND + SPRING_BONUS, regenMultiplier(spring), EPS);
        assertEquals(SPRING_MAX_CHI_BONUS, maxChiBonus(spring), EPS);
        assertEquals(0f, maxChiBonus(shod(GroundKind.NATURAL)), EPS);
    }

    @Test
    void stoneBiomeAloneAddsItsBonus() {
        EarthGround g = new EarthGround(GroundKind.NATURAL, false, false, true, false, false, false, false);
        assertEquals(BENDABLE_GROUND + STONE_BIOME_BONUS, regenMultiplier(g), EPS);
    }

    @Test
    void undergroundAloneAddsItsBonus() {
        EarthGround g = new EarthGround(GroundKind.NATURAL, false, true, false, false, false, false, false);
        assertEquals(BENDABLE_GROUND + UNDERGROUND_BONUS, regenMultiplier(g), EPS);
    }

    @Test
    void metalIsBendableGroundForAMetalbenderRange() {
        // D4: metal under a metalbender counts as bendable ground, including the barefoot range bonus
        EarthGround shod = new EarthGround(GroundKind.METAL, false, false, false, false, false, false, true);
        EarthGround bare = new EarthGround(GroundKind.METAL, true, false, false, false, false, false, true);
        assertEquals(1.0f, rangeMultiplier(shod), EPS);
        assertEquals(1.15f, rangeMultiplier(bare), EPS);
        EarthGround nonBender = new EarthGround(GroundKind.METAL, true, false, false, false, false, false, false);
        assertEquals(RANGE_REDUCED, rangeMultiplier(nonBender), EPS);
    }

    @Test
    void platinumEnclosureNegatesEvenAMetalbender() {
        EarthGround g = new EarthGround(GroundKind.NATURAL, false, false, false, false, false, true, true);
        assertTrue(negated(g));
        assertEquals(0f, regenMultiplier(g), EPS);
        assertEquals(0f, rangeMultiplier(g), EPS);
    }

    @Test
    void ironOnlyEnclosureDoesNotNegateAMetalbender() {
        EarthGround g = new EarthGround(GroundKind.NATURAL, false, false, false, false, true, false, true);
        assertFalse(negated(g));
        assertEquals(BENDABLE_GROUND, regenMultiplier(g), EPS);
        assertEquals(RANGE_BENDABLE, rangeMultiplier(g), EPS);
    }

    @Test
    void metalEnclosureNegatesANonMetalbender() {
        EarthGround caged = new EarthGround(GroundKind.METAL, true, false, false, true, true, false, false);
        assertTrue(negated(caged));
        assertEquals(0f, regenMultiplier(caged), EPS);
        assertEquals(0f, rangeMultiplier(caged), EPS);
    }

    @Test
    void metalbendersAreExemptFromIronButNotFromPlatinum() {
        EarthGround iron = new EarthGround(GroundKind.METAL, true, false, false, false, true, false, true);
        assertFalse(negated(iron));
        assertEquals(BENDABLE_GROUND + BAREFOOT_BONUS, regenMultiplier(iron), EPS);
        EarthGround platinum = new EarthGround(GroundKind.METAL, true, false, false, false, true, true, true);
        assertTrue(negated(platinum));
        assertEquals(0f, regenMultiplier(platinum), EPS);
    }

    @Test
    void lackOfNeedForPrecisionMeansNoAccuracyPenaltyEver() {
        assertEquals(1f, accuracyMultiplier(false, false), EPS);
        assertEquals(1f, accuracyMultiplier(true, false), EPS);
        assertEquals(1f, accuracyMultiplier(false, true), EPS);
        assertEquals(1f, accuracyMultiplier(true, true), EPS);
    }
}
