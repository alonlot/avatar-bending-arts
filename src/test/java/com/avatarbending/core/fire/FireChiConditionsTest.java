package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FireChiConditionsTest {
    private static FireChiConditions.Inputs baseline(float sunHeight) {
        return new FireChiConditions.Inputs(sunHeight, false, false, false, false,
                false, false, false, false, false, false);
    }

    @Test
    void peakNoonWithNoOtherFactorsIsAboveBaseline() {
        assertEquals(1.5f, FireChiConditions.multiplier(baseline(1f)), 0.001f);
    }

    @Test
    void midnightWithNoOtherFactorsIsBelowBaseline() {
        assertEquals(0.5f, FireChiConditions.multiplier(baseline(-1f)), 0.001f);
    }

    @Test
    void sunriseIsExactlyTheNeutralRate() {
        assertEquals(1.0f, FireChiConditions.multiplier(baseline(0f)), 0.001f);
    }

    @Test
    void eclipseNegatesEverythingRegardlessOfOtherBonuses() {
        var inputs = new FireChiConditions.Inputs(1f, true, false, true, true,
                false, false, false, false, true, false);
        assertEquals(0f, FireChiConditions.multiplier(inputs), 0.001f);
    }

    @Test
    void netherStacksWithDaytimeBonus() {
        var noonOnly = baseline(1f);
        var noonInNether = new FireChiConditions.Inputs(1f, false, false, false, true,
                false, false, false, false, false, false);
        assertTrue(FireChiConditions.multiplier(noonInNether) > FireChiConditions.multiplier(noonOnly));
    }

    @Test
    void rainReducesTheMultiplier() {
        var dry = baseline(0f);
        var raining = new FireChiConditions.Inputs(0f, false, false, false, false,
                true, false, false, false, false, false);
        assertTrue(FireChiConditions.multiplier(raining) < FireChiConditions.multiplier(dry));
    }

    @Test
    void breathOfFireNegatesTheRainPenaltyButNotTheNightPenalty() {
        var rainingWithPassive = new FireChiConditions.Inputs(-1f, false, false, false, false,
                true, false, false, false, false, true);
        var nightDryWithPassive = new FireChiConditions.Inputs(-1f, false, false, false, false,
                false, false, false, false, false, true);
        assertEquals(FireChiConditions.multiplier(nightDryWithPassive),
                FireChiConditions.multiplier(rainingWithPassive), 0.001f);
        assertTrue(FireChiConditions.multiplier(rainingWithPassive) < 1.5f);
    }

    @Test
    void breathOfFireNegatesEveryColdAndWetPenaltyButNotTheFullMoon() {
        // night (0.5) with cold + rain + snow + water: all four are cold/wet, all negated.
        var coldWetWithPassive = new FireChiConditions.Inputs(-1f, false, true, false, false,
                true, true, true, false, false, true);
        var coldWetWithoutPassive = new FireChiConditions.Inputs(-1f, false, true, false, false,
                true, true, true, false, false, false);
        assertEquals(0.5f, FireChiConditions.multiplier(coldWetWithPassive), 0.001f);
        assertTrue(FireChiConditions.multiplier(coldWetWithoutPassive) < 0.5f);

        // The full moon is not a cold/wet effect, so the passive does not touch it.
        var fullMoonWithPassive = new FireChiConditions.Inputs(0f, false, false, false, false,
                false, false, false, true, false, true);
        assertEquals(0.7f, FireChiConditions.multiplier(fullMoonWithPassive), 0.001f);
    }

    @Test
    void resultNeverGoesBelowTheFloor() {
        var everythingBad = new FireChiConditions.Inputs(-1f, false, true, false, false,
                true, true, true, true, false, false);
        assertEquals(FireChiConditions.MIN_MULTIPLIER,
                FireChiConditions.multiplier(everythingBad), 0.001f);
    }

    @Test
    void bestCaseIsBelowTheCeilingAndEveryBonusStacks() {
        // noon 1.5 + hot 0.3 + near fire 0.25 + nether 0.5 = 2.55: pins each bonus' size.
        var everythingGood = new FireChiConditions.Inputs(1f, true, false, true, true,
                false, false, false, false, false, false);
        assertEquals(2.55f, FireChiConditions.multiplier(everythingGood), 0.001f);
        assertTrue(FireChiConditions.multiplier(everythingGood) <= FireChiConditions.MAX_MULTIPLIER);
    }

    @Test
    void outOfRangeSunHeightIsClamped() {
        assertEquals(FireChiConditions.multiplier(baseline(1f)),
                FireChiConditions.multiplier(baseline(50f)), 0.001f);
        assertEquals(FireChiConditions.multiplier(baseline(-1f)),
                FireChiConditions.multiplier(baseline(-50f)), 0.001f);
    }

    @Test
    void solarDamageMultiplierIsZeroDuringEclipse() {
        assertEquals(0f, FireChiConditions.solarDamageMultiplier(1f, true), 0.001f);
    }

    @Test
    void solarDamageMultiplierScalesWithSunHeight() {
        assertTrue(FireChiConditions.solarDamageMultiplier(1f, false)
                > FireChiConditions.solarDamageMultiplier(-1f, false));
        assertEquals(1.25f, FireChiConditions.solarDamageMultiplier(1f, false), 0.001f);
        assertEquals(0.75f, FireChiConditions.solarDamageMultiplier(-1f, false), 0.001f);
    }

    @Test
    void worldIsSampledOnlyEveryTenthTick() {
        assertTrue(FireChiConditions.isSampleTick(0));
        assertTrue(FireChiConditions.isSampleTick(10));
        assertTrue(FireChiConditions.isSampleTick(200));
        for (int tick : new int[] {1, 5, 9, 11, 19}) {
            assertFalse(FireChiConditions.isSampleTick(tick), "tick " + tick);
        }
    }

    // ---- R-SUNLESS: the full-moon penalty needs a sky and night ----

    @Test
    void theFullMoonPenaltyAppliesOnlyAtNightUnderASky() {
        assertTrue(FireChiConditions.fullMoonPenaltyApplies(true, true, -1f), "midnight of the full-moon day");
        assertTrue(FireChiConditions.fullMoonPenaltyApplies(true, true, -0.01f));
        assertFalse(FireChiConditions.fullMoonPenaltyApplies(true, true, 1f), "noon on the full-moon day: no moon up");
        assertFalse(FireChiConditions.fullMoonPenaltyApplies(true, true, 0f), "sunrise/sunset is not night");
        assertFalse(FireChiConditions.fullMoonPenaltyApplies(false, true, 0f), "the Nether/End read sun height 0");
        assertFalse(FireChiConditions.fullMoonPenaltyApplies(false, true, -1f), "no sky, no moon, whatever the clock says");
        assertFalse(FireChiConditions.fullMoonPenaltyApplies(true, false, -1f), "not a full moon");
    }

    @Test
    void theSunlessDimensionsAndDaylightAreNotPenalisedAtAFullMoonDay() {
        // Through the real wiring shape: the sampler feeds fullMoonPenaltyApplies(...) into Inputs.isFullMoon.
        float nether = FireChiConditions.multiplier(new FireChiConditions.Inputs(0f, false, false, false, true,
                false, false, false, FireChiConditions.fullMoonPenaltyApplies(false, true, 0f), false, false));
        assertEquals(1.5f, nether, 0.001f, "the Nether bonus is not eaten by the overworld's moon");
        float noon = FireChiConditions.multiplier(new FireChiConditions.Inputs(1f, false, false, false, false,
                false, false, false, FireChiConditions.fullMoonPenaltyApplies(true, true, 1f), false, false));
        assertEquals(1.5f, noon, 0.001f);
        float midnight = FireChiConditions.multiplier(new FireChiConditions.Inputs(-1f, false, false, false, false,
                false, false, false, FireChiConditions.fullMoonPenaltyApplies(true, true, -1f), false, false));
        assertEquals(0.2f, midnight, 0.001f, "midnight 0.5 minus the moon's 0.3");
    }
}
