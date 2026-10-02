package com.avatarbending.core.fire;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FanTheFlameRulesTest {
    @Test
    void pulsesOnlyOnceEveryPeriod() {
        assertTrue(FanTheFlameRules.isPulseTick(0));
        assertTrue(FanTheFlameRules.isPulseTick(FanTheFlameRules.PERIOD_TICKS));
        assertTrue(FanTheFlameRules.isPulseTick(5 * FanTheFlameRules.PERIOD_TICKS));
        for (int tick = 1; tick < FanTheFlameRules.PERIOD_TICKS; tick++) {
            assertFalse(FanTheFlameRules.isPulseTick(tick), "tick " + tick);
        }
    }

    @Test
    void aPulseNeverPlacesMoreThanTwoFiresAndScansAModestRadius() {
        // Pins the documented bounds: a bonfire next to an idle player must not torch a forest.
        assertEquals(2, FanTheFlameRules.MAX_SPREAD_PER_PULSE);
        assertTrue(FanTheFlameRules.RADIUS <= 6);
        assertTrue(FanTheFlameRules.PERIOD_TICKS >= 20);
    }

    @Test
    void theDoFireTickRuleGatesTheWholePassive() {
        assertTrue(FanTheFlameRules.mayScan(true));
        assertFalse(FanTheFlameRules.mayScan(false), "doFireTick=false: a firebender must not spread fire");
    }

    @Test
    void aCellIsLitOnlyWhenItsFloorBurnsOutAndNobodyStandsInIt() {
        assertTrue(FanTheFlameRules.mayLight(false, false));
        assertFalse(FanTheFlameRules.mayLight(true, false), "infiniburn floor: that fire would never go out");
        assertFalse(FanTheFlameRules.mayLight(false, true), "a creature (the bender included) stands in the cell");
        assertFalse(FanTheFlameRules.mayLight(true, true));
    }
}
