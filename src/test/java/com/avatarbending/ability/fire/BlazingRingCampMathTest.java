package com.avatarbending.ability.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlazingRingCampMathTest {

    @Test
    void onlyAFullHoldRaisesTheCampRing() {
        assertFalse(BlazingRingCampMath.isCampHold(0f), "a tap is the kick");
        assertFalse(BlazingRingCampMath.isCampHold(0.5f));
        assertTrue(BlazingRingCampMath.isCampHold(BlazingRingCampMath.THRESHOLD));
        assertTrue(BlazingRingCampMath.isCampHold(1f));
        assertFalse(BlazingRingCampMath.isCampHold(Float.NaN));
    }

    @Test
    void radiusGrowsWithTheHoldFromThreeAndAHalfToEight() {
        assertEquals(3.5, BlazingRingCampMath.radiusFor(BlazingRingCampMath.THRESHOLD), 1e-9);
        assertEquals(8.0, BlazingRingCampMath.radiusFor(1f), 1e-9);
        double mid = BlazingRingCampMath.radiusFor((BlazingRingCampMath.THRESHOLD + 1f) / 2f);
        assertTrue(mid > 3.5 && mid < 8.0);
        assertEquals(8.0, BlazingRingCampMath.radiusFor(5f), 1e-9, "clamped");
        assertEquals(3.5, BlazingRingCampMath.radiusFor(0.1f), 1e-9, "clamped");
        assertEquals(3.5, BlazingRingCampMath.radiusFor(Float.NaN), 1e-9);
    }

    @Test
    void breathSwellsOverTheExhaleAndSettlesOverTheInhaleEveryPeriod() {
        assertEquals(0.0, BlazingRingCampMath.breath(0), 1e-9);
        double prev = -1;
        for (int a = 0; a < BlazingRingCampMath.EXHALE_TICKS; a++) {
            double b = BlazingRingCampMath.breath(a);
            assertTrue(b > prev, "swelling at " + a);
            prev = b;
        }
        assertTrue(BlazingRingCampMath.breath(BlazingRingCampMath.EXHALE_TICKS) > 0.99, "peak at the end of the exhale");
        prev = 2;
        for (int a = BlazingRingCampMath.EXHALE_TICKS; a < BlazingRingCampMath.PERIOD_TICKS; a++) {
            double b = BlazingRingCampMath.breath(a);
            assertTrue(b < prev, "settling at " + a);
            prev = b;
        }
        for (int a = 0; a < BlazingRingCampMath.PERIOD_TICKS; a++) {
            assertEquals(BlazingRingCampMath.breath(a), BlazingRingCampMath.breath(a + BlazingRingCampMath.PERIOD_TICKS), 1e-12);
            assertTrue(BlazingRingCampMath.breath(a) >= 0 && BlazingRingCampMath.breath(a) <= 1);
        }
        double seconds = BlazingRingCampMath.PERIOD_TICKS / 20.0;
        assertTrue(seconds >= 1.5 && seconds <= 2.0, "a breath every 1.5-2 s");
    }

    @Test
    void exhaleStartsOncePerPeriod() {
        int starts = 0;
        for (int a = 0; a < BlazingRingCampMath.LIFE_TICKS; a++) if (BlazingRingCampMath.exhaleStart(a)) starts++;
        assertEquals((BlazingRingCampMath.LIFE_TICKS + BlazingRingCampMath.PERIOD_TICKS - 1) / BlazingRingCampMath.PERIOD_TICKS, starts);
        assertTrue(BlazingRingCampMath.exhaleStart(0));
    }

    @Test
    void ringGrowsInThenSwellsAndFlamesRiseWithTheBreath() {
        assertEquals(0.0, BlazingRingCampMath.radiusAt(8.0, 0), 1e-9);
        assertTrue(BlazingRingCampMath.radiusAt(8.0, 5) < BlazingRingCampMath.radiusAt(8.0, BlazingRingCampMath.GROW_TICKS));
        double atRest = BlazingRingCampMath.radiusAt(8.0, BlazingRingCampMath.PERIOD_TICKS); // breath 0
        double atPeak = BlazingRingCampMath.radiusAt(8.0, BlazingRingCampMath.PERIOD_TICKS + BlazingRingCampMath.EXHALE_TICKS);
        assertEquals(8.0, atRest, 1e-9);
        assertEquals(8.4, atPeak, 0.01, "swells 5 %");
        assertEquals(BlazingRingCampMath.REST_HEIGHT, BlazingRingCampMath.flameHeight(0), 1e-9);
        assertEquals(BlazingRingCampMath.SWELL_HEIGHT, BlazingRingCampMath.flameHeight(BlazingRingCampMath.EXHALE_TICKS), 0.01);
        assertTrue(BlazingRingCampMath.REST_HEIGHT >= 1.5 && BlazingRingCampMath.SWELL_HEIGHT <= 3.0);
    }

    @Test
    void bandHurtsACrossingCreatureNotOneWellInsideOrOutside() {
        double r = 6.0;
        // 0.6 wide, 1.8 tall creature centred at distance d along +x
        assertTrue(touches(r, 6.0), "on the line");
        assertTrue(touches(r, 6.9), "in the outer half of the band");
        assertTrue(touches(r, 5.2), "in the inner half of the band");
        assertFalse(touches(r, 3.0), "well inside");
        assertFalse(touches(r, 0.0), "the caster's own spot");
        assertFalse(touches(r, 9.0), "well outside");
        // above the flames
        assertFalse(BlazingRingCampMath.touchesBand(0, 0, 0, r, 5.7, 4.0, -0.3, 6.3, 5.8, 0.3));
    }

    private static boolean touches(double radius, double d) {
        return BlazingRingCampMath.touchesBand(0, 0, 0, radius, d - 0.3, 0, -0.3, d + 0.3, 1.8, 0.3);
    }

    @Test
    void lifeIsTheCap() {
        assertEquals(140, BlazingRingCampMath.LIFE_TICKS);
        assertTrue(BlazingRingCampMath.MAX_RADIUS <= 8.0 && BlazingRingCampMath.MIN_RADIUS >= 3.5);
    }
}
