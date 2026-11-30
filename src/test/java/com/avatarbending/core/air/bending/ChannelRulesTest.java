package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.bending.ChannelRules.EndReason.*;
import static org.junit.jupiter.api.Assertions.*;

class ChannelRulesTest {
    @Test
    void endReasonsInPriorityOrder() {
        assertEquals(DEAD, ChannelRules.check(false, 1, 10, 1f, 50f, true, true));
        assertEquals(REPRESSED, ChannelRules.check(true, 1, 10, 1f, 50f, true, true));
        assertEquals(SNEAK, ChannelRules.check(true, 1, 10, 1f, 50f, false, true));
        assertEquals(CHI_OUT, ChannelRules.check(true, 1, 10, 1f, 0.5f, false, false));
        assertEquals(EXPIRED, ChannelRules.check(true, 11, 10, 1f, 50f, false, false));
        assertEquals(NONE, ChannelRules.check(true, 10, 10, 1f, 50f, false, false), "the last allowed tick still runs");
    }

    @Test
    void aFreeChannelNeverRunsOutOfChi() {
        assertEquals(NONE, ChannelRules.check(true, 1, 10, 0f, 0f, false, false));
        assertEquals(CHI_OUT, ChannelRules.check(true, 1, 10, 1f, Float.NaN, false, false), "NaN chi cannot pay");
    }

    @Test
    void switchingTheEquippedAbilityEndsTheChannelRightAfterDeath() {
        assertEquals(DEAD, ChannelRules.check(false, 1, 10, 1f, 50f, true, true, true));
        assertEquals(UNEQUIPPED, ChannelRules.check(true, 1, 10, 1f, 50f, true, true, true));
        assertEquals(REPRESSED, ChannelRules.check(true, 1, 10, 1f, 50f, true, true, false));
        assertEquals(NONE, ChannelRules.check(true, 1, 10, 1f, 50f, false, false, false));
    }

    @Test
    void aCreativeChannelPaysNothingAndNeverRunsOutOfChi() {
        assertEquals(0f, ChannelRules.drainFor(2f, true));
        assertEquals(2f, ChannelRules.drainFor(2f, false));
        assertEquals(0f, ChannelRules.drainFor(-1f, false), "a negative drain is no drain");
        assertEquals(0f, ChannelRules.drainFor(Float.NaN, false));
        assertEquals(NONE, ChannelRules.check(true, 1, 10, ChannelRules.drainFor(5f, true), 0f, false, false),
                "creative with an empty pool keeps channelling (drift E8)");
    }
}
