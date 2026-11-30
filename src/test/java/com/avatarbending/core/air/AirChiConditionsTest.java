package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.AirChiConditions.*;
import static org.junit.jupiter.api.Assertions.*;

class AirChiConditionsTest {

    private static Inputs plain() { return new Inputs(false, 0, false, 0, false, 0); }

    @Test
    void ordinaryGroundIsTheBaseline() {
        assertEquals(1f, multiplier(plain()), 1e-6f);
    }

    @Test
    void everyStrongerConditionRaisesChi() {
        assertTrue(multiplier(new Inputs(true, 0, false, 0, false, 0)) > 1f, "open sky");
        assertTrue(multiplier(new Inputs(false, 60, false, 0, false, 0)) > 1f, "altitude");
        assertTrue(multiplier(new Inputs(false, 0, true, 0, false, 0)) > 1f, "autumn");
        assertTrue(multiplier(new Inputs(false, 0, false, 1, false, 0)) > 1f, "rain wind");
        assertTrue(multiplier(new Inputs(false, 0, false, 2, false, 0))
                > multiplier(new Inputs(false, 0, false, 1, false, 0)), "thunder beats rain");
    }

    @Test
    void everyWeakerConditionLowersChiButNeverToZero() {
        float enclosed = multiplier(new Inputs(false, 0, false, 0, true, 0));
        float deep = multiplier(new Inputs(false, 0, false, 0, true, 64));
        assertTrue(enclosed < 1f);
        assertTrue(deep < enclosed, "deep underground stacks on enclosure");
        assertTrue(deep >= FLOOR, "sealed in a room only reduces it (line 96)");
    }

    @Test
    void nothingNegatesAir() {
        for (boolean sky : new boolean[]{true, false})
            for (boolean autumn : new boolean[]{true, false})
                for (boolean enclosed : new boolean[]{true, false})
                    for (int wind = -3; wind <= 5; wind++)
                        for (double alt : new double[]{-500, 0, 500, Double.NaN})
                            assertTrue(multiplier(new Inputs(sky, alt, autumn, wind, enclosed, -alt)) >= FLOOR);
    }

    @Test
    void theCeilingIsLowAndReachableOnlyWithEverything() {
        float best = multiplier(new Inputs(true, 500, true, 2, false, 0));
        assertEquals(CEILING, best, 1e-6f, "everything together is clamped at the ceiling");
        assertTrue(CEILING < 2.0f, "lower than water's full moon (ChiPool javadoc: 2.0)");
        assertTrue(FLOOR > 0f);
    }

    @Test
    void altitudeBonusSaturates() {
        float mid = multiplier(new Inputs(false, ALTITUDE_FULL_AT / 2, false, 0, false, 0));
        float full = multiplier(new Inputs(false, ALTITUDE_FULL_AT, false, 0, false, 0));
        float beyond = multiplier(new Inputs(false, ALTITUDE_FULL_AT * 4, false, 0, false, 0));
        assertTrue(mid < full);
        assertEquals(full, beyond, 1e-6f);
    }

    @Test
    void depthOnlyCountsWithoutSky() {
        assertEquals(multiplier(new Inputs(true, 0, false, 0, false, 0)),
                multiplier(new Inputs(true, 0, false, 0, false, 64)), 1e-6f,
                "a ravine floor open to the sky is not 'deep underground'");
    }

    @Test
    void infiniteAltitudeSaturatesInsteadOfVanishing() {
        float full = multiplier(new Inputs(false, ALTITUDE_FULL_AT, false, 0, false, 0));
        assertEquals(full, multiplier(new Inputs(false, Double.POSITIVE_INFINITY, false, 0, false, 0)), 1e-6f,
                "+Infinity above sea level is as high as it gets, not zero");
        assertEquals(1f, multiplier(new Inputs(false, Double.NEGATIVE_INFINITY, false, 0, false, 0)), 1e-6f,
                "-Infinity above sea level gives no altitude bonus");
        assertEquals(1f, multiplier(new Inputs(false, Double.NaN, false, 0, false, 0)), 1e-6f,
                "NaN gives no altitude bonus");
    }

    @Test
    void infiniteDepthIsDeepAndNaNDepthIsNot() {
        float deep = multiplier(new Inputs(false, 0, false, 0, true, 64));
        assertEquals(deep, multiplier(new Inputs(false, 0, false, 0, true, Double.POSITIVE_INFINITY)), 1e-6f);
        float enclosedOnly = multiplier(new Inputs(false, 0, false, 0, true, 0));
        assertEquals(enclosedOnly, multiplier(new Inputs(false, 0, false, 0, true, Double.NaN)), 1e-6f);
        assertEquals(enclosedOnly, multiplier(new Inputs(false, 0, false, 0, true, Double.NEGATIVE_INFINITY)), 1e-6f);
    }

    @Test
    void anEnclosedPlayerGetsNoAltitudeBonus() {
        // A sealed room on a mountain top, or anywhere in a dimension without sky light (the Nether):
        // being high up does not help when no air moves around you.
        assertEquals(multiplier(new Inputs(false, 0, false, 0, true, 0)),
                multiplier(new Inputs(false, ALTITUDE_FULL_AT, false, 0, true, 0)), 1e-6f);
        assertTrue(multiplier(new Inputs(false, ALTITUDE_FULL_AT, false, 0, false, 0)) > 1f,
                "a covered but not sealed spot (a shelter with a window) still counts altitude");
        assertTrue(multiplier(new Inputs(true, ALTITUDE_FULL_AT, false, 0, false, 0))
                > multiplier(new Inputs(true, 0, false, 0, false, 0)), "open sky counts altitude");
    }
}
