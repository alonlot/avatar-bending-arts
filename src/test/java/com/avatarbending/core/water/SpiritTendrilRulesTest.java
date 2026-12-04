package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Ocean Spirit's tendril (round-2 item 16): reach, timing, pull, colours, spots and the coil geometry. */
class SpiritTendrilRulesTest {
    @Test
    void numbersMatchTheSpec() {
        assertEquals(16.0, SpiritTendrilRules.RANGE, 1e-9);
        assertEquals(0.8, SpiritTendrilRules.TUBE_RADIUS, 1e-9);
        assertEquals(30, SpiritTendrilRules.WRAP_TICKS, "the wrap holds 1.5 s");
        assertEquals(0x1659cb, SpiritTendrilRules.BODY_RGB);
        assertEquals(0x072e8c, SpiritTendrilRules.SHADE_RGB);
        assertEquals(0x83cfea, SpiritTendrilRules.SPOT_RGB);
        assertTrue(SpiritTendrilRules.inRange(16.0) && !SpiritTendrilRules.inRange(16.1));
        assertFalse(SpiritTendrilRules.inRange(Double.NaN));
    }

    @Test
    void pullIsFourToSixBlocks() {
        for (double d = 0; d <= 16; d += 0.5) {
            double p = SpiritTendrilRules.pullDistance(d);
            assertTrue(p >= 4.0 && p <= 6.0, "pull " + p + " for water at " + d);
        }
        assertEquals(4.0, SpiritTendrilRules.pullDistance(1.0), 1e-9);
        assertEquals(6.0, SpiritTendrilRules.pullDistance(12.0), 1e-9);
        assertEquals(5.0, SpiritTendrilRules.pullDistance(3.5), 1e-9);
        assertEquals(4.0, SpiritTendrilRules.pullDistance(Double.NaN), 1e-9);
    }

    @Test
    void creativeAndSpectatorAreNeverDragged() {
        assertTrue(SpiritTendrilRules.draggable(false, false));
        assertFalse(SpiritTendrilRules.draggable(true, false));
        assertFalse(SpiritTendrilRules.draggable(false, true));
    }

    @Test
    void phasesRunRiseWrapPullWithdraw() {
        assertEquals(SpiritTendrilRules.Phase.RISE, SpiritTendrilRules.phaseAt(0));
        assertEquals(SpiritTendrilRules.Phase.WRAP, SpiritTendrilRules.phaseAt(SpiritTendrilRules.RISE_TICKS));
        assertEquals(SpiritTendrilRules.Phase.PULL,
                SpiritTendrilRules.phaseAt(SpiritTendrilRules.RISE_TICKS + SpiritTendrilRules.WRAP_TICKS));
        assertEquals(SpiritTendrilRules.Phase.WITHDRAW, SpiritTendrilRules.phaseAt(
                SpiritTendrilRules.RISE_TICKS + SpiritTendrilRules.WRAP_TICKS + SpiritTendrilRules.PULL_TICKS));
        assertEquals(SpiritTendrilRules.Phase.DONE, SpiritTendrilRules.phaseAt(SpiritTendrilRules.lifeTicks()));
    }

    @Test
    void reachRisesHoldsAndSinks() {
        assertEquals(0.0, SpiritTendrilRules.reach(0), 1e-9);
        assertTrue(SpiritTendrilRules.reach(4) > 0.4, "fast at first");
        assertEquals(1.0, SpiritTendrilRules.reach(SpiritTendrilRules.RISE_TICKS), 1e-9);
        assertEquals(1.0, SpiritTendrilRules.reach(SpiritTendrilRules.RISE_TICKS + 20), 1e-9);
        assertEquals(0.0, SpiritTendrilRules.reach(SpiritTendrilRules.lifeTicks()), 1e-9);
        assertTrue(SpiritTendrilRules.reach(SpiritTendrilRules.lifeTicks() - 1) < 0.2);
    }

    @Test
    void spotsAreEightToTwelveAndThreeToSixTenthsOfABlock() {
        for (long seed = 0; seed < 200; seed++) {
            int n = SpiritTendrilRules.spotCount(seed);
            assertTrue(n >= 8 && n <= 12, "count " + n);
            for (int i = 0; i < n; i++) {
                double[] s = SpiritTendrilRules.spot(seed, i);
                assertTrue(s[0] >= 0.05 && s[0] <= 0.95, "along " + s[0]);
                assertTrue(s[2] >= 0.3 && s[2] <= 0.6, "size " + s[2]);
            }
        }
    }

    @Test
    void colourRunsFromTheShadeToTheBody() {
        assertEquals(0x072e8c, SpiritTendrilRules.colourAt(0));
        assertEquals(0x1659cb, SpiritTendrilRules.colourAt(1));
        assertEquals(0x072e8c, SpiritTendrilRules.colourAt(-3));
        assertEquals(0x1659cb, SpiritTendrilRules.colourAt(9));
    }

    @Test
    void theSpineLeavesTheWaterAndEndsWrappedRoundTheOffender() {
        double tx = 6, ty = 0, tz = -2;
        double[][] full = SpiritTendrilRules.spine(tx, ty, tz, 1.0, 40, 0.0);
        assertEquals(0.0, full[0][0], 1e-9);
        assertEquals(0.0, full[0][2], 1e-9);
        double peak = 0;
        for (double[] p : full) peak = Math.max(peak, p[1]);
        assertTrue(peak >= 2.4, "an arch at least 2.4 high, got " + peak);
        double[] tip = full[39];
        assertEquals(tx, tip[0], SpiritTendrilRules.WRAP_RADIUS + 1e-6);
        assertEquals(tz, tip[2], SpiritTendrilRules.WRAP_RADIUS + 1e-6);
        assertTrue(tip[1] <= ty + 1.0 && tip[1] >= ty, "the tip ends low on the body, got " + tip[1]);
        double[][] half = SpiritTendrilRules.spine(tx, ty, tz, 0.5, 40, 0.0);
        assertTrue(Math.hypot(half[39][0], half[39][2]) < Math.hypot(tx, tz), "half reach stops short of the offender");
        for (double[] p : full) for (double v : p) assertTrue(Double.isFinite(v));
    }

    @Test
    void radiusTapersFromTheRootToTheCoil() {
        assertEquals(0.8, SpiritTendrilRules.radiusAt(0), 1e-9);
        assertEquals(SpiritTendrilRules.COIL_RADIUS, SpiritTendrilRules.radiusAt(1), 1e-9);
        assertTrue(SpiritTendrilRules.radiusAt(0.5) < 0.8 && SpiritTendrilRules.radiusAt(0.5) > SpiritTendrilRules.COIL_RADIUS);
    }
}
