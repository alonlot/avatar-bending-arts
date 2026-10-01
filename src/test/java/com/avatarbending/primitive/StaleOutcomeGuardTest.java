package com.avatarbending.primitive;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StaleOutcomeGuardTest {
    @Test
    void aLateOutcomeOfThePreviousCastIsIgnoredWhileTheLocalPlayerIsChargingAgain() {
        assertTrue(StaleOutcomeGuard.ignoreOutcome(true, true),
                "a late RECOVER/RELEASE must not stop the NEW predicted charge (final-review M1)");
    }

    @Test
    void outcomesApplyWhenTheLocalPlayerIsNotHoldingTheKey() {
        assertFalse(StaleOutcomeGuard.ignoreOutcome(true, false));
    }

    @Test
    void otherPlayersOutcomesAreNeverIgnored() {
        assertFalse(StaleOutcomeGuard.ignoreOutcome(false, true),
                "the local key says nothing about a bystander");
        assertFalse(StaleOutcomeGuard.ignoreOutcome(false, false));
    }
}
