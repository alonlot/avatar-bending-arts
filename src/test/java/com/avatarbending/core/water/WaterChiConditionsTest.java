package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class WaterChiConditionsTest {
    private static final long DAY = 24000L;
    private static final long NOON = 6000L;
    private static final long FULL_MOON_MIDNIGHT = 18000L;             // day 0, phase 0
    private static final long NEW_MOON_MIDNIGHT = 4 * DAY + 18000L;    // phase 4
    private static final long HALF_MOON_MIDNIGHT = 2 * DAY + 18000L;   // phase 2
    private static final long ECLIPSE_MIDNIGHT = 56 * DAY + 18000L;    // 8th full moon

    /** A neutral bender: dry weather, temperate biome, overworld, a source nearby, nothing special. */
    private static WaterChiConditions.Inputs at(long dayTime) {
        return new WaterChiConditions.Inputs(dayTime, false, false, false, false, false,
                false, true, false, false, false);
    }

    @Test
    void dayBaselineIsOne() {
        assertEquals(1.0f, WaterChiConditions.multiplier(at(NOON)), 1e-4f);
    }

    @Test
    void fullMoonMidnightIsTheZenith() {
        assertEquals(2.0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT)), 1e-4f);
    }

    @Test
    void newMoonMidnightIsStillStrongerThanDay() {
        assertEquals(1.4f, WaterChiConditions.multiplier(at(NEW_MOON_MIDNIGHT)), 1e-4f);
    }

    @Test
    void eclipseNegatesEverything() {
        var best = new WaterChiConditions.Inputs(ECLIPSE_MIDNIGHT, true, false, true, false, false,
                true, true, true, true, false);
        assertEquals(0f, WaterChiConditions.multiplier(best), 0f);
        assertTrue(WaterChiConditions.negated(best));
    }

    @Test
    void strippedBenderIsNegatedAtAnyTime() {
        var stripped = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                false, true, false, false, true);
        assertEquals(0f, WaterChiConditions.multiplier(stripped), 0f);
        assertEquals(0f, WaterChiConditions.constructScale(stripped), 0f);
    }

    @Test
    void configuredPeriodIsHonoured() {
        // with period 1 every full moon is eclipsed, so day 0's full moon at 18000 is too
        assertEquals(0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT), 1), 0f);
        assertEquals(2.0f, WaterChiConditions.multiplier(at(FULL_MOON_MIDNIGHT), 8), 1e-4f);
    }

    @Test
    void rainAndSnowGiveOneBonusNotTwo() {
        var rain = new WaterChiConditions.Inputs(NOON, true, false, false, false, false,
                false, true, false, false, false);
        var both = new WaterChiConditions.Inputs(NOON, true, true, false, false, false,
                false, true, false, false, false);
        assertEquals(1.3f, WaterChiConditions.multiplier(rain), 1e-4f);
        assertEquals(1.3f, WaterChiConditions.multiplier(both), 1e-4f);
    }

    @Test
    void coldBiomeIsASmallerStandingBonusThanPrecipitation() {
        var cold = new WaterChiConditions.Inputs(NOON, false, false, true, false, false,
                false, true, false, false, false);
        float coldGain = WaterChiConditions.multiplier(cold) - 1f;
        assertTrue(coldGain > 0f && coldGain < WaterChiConditions.PRECIPITATION_BONUS);
    }

    @Test
    void noSourceInRangeWeakens() {
        var dry = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                false, false, false, false, false);
        assertEquals(0.6f, WaterChiConditions.multiplier(dry), 1e-4f);
    }

    @Test
    void standingInWaterStrengthens() {
        var wet = new WaterChiConditions.Inputs(NOON, false, false, false, false, false,
                true, true, false, false, false);
        assertEquals(1.25f, WaterChiConditions.multiplier(wet), 1e-4f);
    }

    @Test
    void hotNetherWithoutWaterHitsTheFloor() {
        var worst = new WaterChiConditions.Inputs(NOON, false, false, false, true, true,
                false, false, false, false, false);
        assertEquals(WaterChiConditions.MIN_MULTIPLIER, WaterChiConditions.multiplier(worst), 1e-6f);
    }

    @Test
    void everythingGoodHitsTheCeiling() {
        var best = new WaterChiConditions.Inputs(FULL_MOON_MIDNIGHT, true, false, true, false, false,
                true, true, true, true, false);
        assertEquals(WaterChiConditions.MAX_MULTIPLIER, WaterChiConditions.multiplier(best), 1e-6f);
    }

    @Test
    void costHalvesAtFullMoonMidnightAndIsFullByDay() {
        assertEquals(0.5f, WaterChiConditions.costMultiplier(at(FULL_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(0.75f, WaterChiConditions.costMultiplier(at(HALF_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.0f, WaterChiConditions.costMultiplier(at(NOON)), 1e-4f);
    }

    @Test
    void constructMassRoughlyDoublesAtFullMoon() {
        assertEquals(2.0f, WaterChiConditions.constructScale(at(FULL_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.25f, WaterChiConditions.constructScale(at(NEW_MOON_MIDNIGHT)), 1e-4f);
        assertEquals(1.0f, WaterChiConditions.constructScale(at(NOON)), 1e-4f);
    }

    @Test
    void constructsCollapseDuringTheEclipse() {
        assertEquals(0f, WaterChiConditions.constructScale(at(ECLIPSE_MIDNIGHT)), 0f);
    }
}
