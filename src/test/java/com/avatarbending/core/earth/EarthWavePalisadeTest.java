package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthWavePalisadeTest {
    @Test
    void onlyAJingFullReleaseDrawsThePalisade() {
        assertFalse(EarthWavePalisade.isPalisade(1f), "the plain tap keeps the low surge");
        assertFalse(EarthWavePalisade.isPalisade(Float.NaN));
        assertTrue(EarthWavePalisade.isPalisade(JingMeter.FULL_RELEASE_MULTIPLIER));
        assertTrue(EarthWavePalisade.isPalisade(3f));
    }

    @Test
    void fiveThinPlanksSideBySideAcrossThePath() {
        assertEquals(5, EarthWavePalisade.PLANKS);
        float sum = 0;
        for (int i = 0; i < EarthWavePalisade.PLANKS; i++) sum += EarthWavePalisade.offset(i);
        assertEquals(0f, sum, 1e-5, "centred on the path");
        for (int i = 1; i < EarthWavePalisade.PLANKS; i++) {
            float gap = EarthWavePalisade.offset(i) - EarthWavePalisade.offset(i - 1);
            assertEquals(EarthWavePalisade.SPACING, gap, 1e-5);
            assertTrue(EarthWavePalisade.WIDTH <= gap, "planks do not overlap");
        }
        assertTrue(EarthWavePalisade.DEPTH < 0.4f && EarthWavePalisade.WIDTH > 0.9f, "thin planks, about 1 wide");
    }

    @Test
    void heightsAreOneSixToTwoTwoAndJagged() {
        float min = 9, max = 0;
        for (int i = 0; i < EarthWavePalisade.PLANKS; i++) {
            float h = EarthWavePalisade.height(i);
            assertTrue(h >= 1.6f && h <= 2.2f, "plank " + i + " height " + h);
            min = Math.min(min, h);
            max = Math.max(max, h);
            if (i > 0) assertNotEquals(h, EarthWavePalisade.height(i - 1), "neighbours differ (jagged)");
            assertTrue(Math.abs(EarthWavePalisade.tipShift(i)) < EarthWavePalisade.WIDTH / 2f, "point stays on the plank");
        }
        assertTrue(max - min >= 0.5f);
    }

    @Test
    void leansTwentyDegreesForward() {
        assertEquals(20f, EarthWavePalisade.LEAN_DEG);
        assertEquals(2.2 * Math.sin(Math.toRadians(20)), EarthWavePalisade.topLean(1), 1e-4);
        assertTrue(EarthWavePalisade.topLean(1) > 0.7f);
    }

    @Test
    void planksStandUpOutOfTheGround() {
        assertEquals(0.25f, EarthWavePalisade.rise(0f), 1e-5);
        assertEquals(1f, EarthWavePalisade.rise(EarthWavePalisade.RISE_TICKS), 1e-5);
        assertTrue(EarthWavePalisade.rise(2) > EarthWavePalisade.rise(1));
    }

    @Test
    void looseSourcesAreSheetsOfBlockParticles() {
        for (String p : new String[]{"gravel", "sand", "red_sand", "soul_sand", "coal_block", "coal_ore", "deepslate_coal_ore"}) {
            assertTrue(EarthWavePalisade.isLoose(p), p);
        }
        for (String p : new String[]{"stone", "dirt", "sandstone", "iron_ore", "grass_block"}) {
            assertFalse(EarthWavePalisade.isLoose(p), p);
        }
        assertFalse(EarthWavePalisade.isLoose(null));
    }

    @Test
    void theSheetIsThreeToFourHighAndLeansForward() {
        int n = 6;
        float top = EarthWavePalisade.sheetLayerHeight(n - 1, n);
        assertTrue(top >= EarthWavePalisade.SHEET_MIN_HEIGHT && top <= EarthWavePalisade.SHEET_MAX_HEIGHT, "top " + top);
        for (int i = 1; i < n; i++) {
            assertTrue(EarthWavePalisade.sheetLayerHeight(i, n) > EarthWavePalisade.sheetLayerHeight(i - 1, n));
        }
        assertTrue(EarthWavePalisade.sheetForward(3f) > 1.2f, "leans over");
        assertEquals(0f, EarthWavePalisade.sheetForward(0f), 1e-6);
    }
}
