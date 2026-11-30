package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SwampElderRulesTest {

    @Test
    void sellsForSixteenEmeraldsOnlyAfterPhaseChange() {
        assertEquals(SwampElderRules.Verdict.SELL, SwampElderRules.decide(true, false, true, false, 16));
        assertEquals(SwampElderRules.Verdict.SELL, SwampElderRules.decide(true, false, true, false, 64));
        assertEquals(SwampElderRules.Verdict.NEEDS_EMERALDS, SwampElderRules.decide(true, false, true, false, 15));
        assertEquals(SwampElderRules.Verdict.NEEDS_PHASE_CHANGE, SwampElderRules.decide(true, false, false, false, 16));
    }

    @Test
    void refusesOthers() {
        assertEquals(SwampElderRules.Verdict.NOT_WATER, SwampElderRules.decide(false, false, true, false, 16));
        assertEquals(SwampElderRules.Verdict.BLOODBENDER, SwampElderRules.decide(true, true, true, false, 16));
        assertEquals(SwampElderRules.Verdict.ALREADY_KNOWN, SwampElderRules.decide(true, false, true, true, 16));
    }
}
