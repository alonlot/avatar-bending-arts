package com.avatarbending.core.air.bending;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static com.avatarbending.core.air.bending.FloatGrants.Reason.*;
import static org.junit.jupiter.api.Assertions.*;

class FloatGrantsTest {
    @Test
    void theFirstReasonTurnsMayflyOnAndTheLastTurnsItOff() {
        FloatGrants g = new FloatGrants();
        UUID p = UUID.randomUUID();
        assertTrue(g.grant(p, SPOUT, false));
        assertFalse(g.grant(p, FLIGHT, true), "already on: nothing to do");
        assertFalse(g.revoke(p, SPOUT), "FLIGHT still holds it");
        assertTrue(g.revoke(p, FLIGHT), "last reason gone: turn it off");
        assertFalse(g.any(p));
    }

    @Test
    void neverTurnsOffAMayflyItDidNotTurnOn() {
        FloatGrants g = new FloatGrants();
        UUID creative = UUID.randomUUID();
        assertFalse(g.grant(creative, SPOUT, true), "creative already flies");
        assertFalse(g.revoke(creative, SPOUT), "4B never revokes a mayfly it did not grant (R4B-FLOAT)");
    }

    @Test
    void revokingAnUngrantedReasonIsANoOpAndClearDropsEverything() {
        FloatGrants g = new FloatGrants();
        UUID p = UUID.randomUUID();
        assertFalse(g.revoke(p, BOARD));
        g.grant(p, BOARD, false);
        g.grant(p, SCOOTER, false);
        assertTrue(g.clear(p), "clear turns off what 4B turned on");
        assertFalse(g.has(p, BOARD));
    }
}
