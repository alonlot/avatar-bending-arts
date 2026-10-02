package com.avatarbending.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 1C Task 6, ruling P19: the server-side state change behind CCancelChargePacket. */
class ChargeCancelTest {
    private static final String FISTS = "avatarbending:fire_fists";
    private static final String OTHER = "avatarbending:fire_whip";

    @Test
    void cancelClearsTheStartAndReturnsIt() {
        BenderState s = new BenderState();
        s.stampChargeStart(FISTS, 100);
        var cancelled = s.cancelCharge(FISTS);
        assertEquals(new ChargeClock.Start(FISTS, 100), cancelled);
        assertNull(s.chargeStart(), "the start must be gone after a cancel");
    }

    @Test
    void aCancelledStartNoLongerChargesALaterRelease() {
        BenderState s = new BenderState();
        s.stampChargeStart(FISTS, 100);
        s.cancelCharge(FISTS);
        assertEquals(0f, ChargeClock.chargeAt(s.chargeStart(), FISTS, 100 + ChargeClock.MAX_CHARGE_TICKS * 2));
    }

    @Test
    void cancellingWithNoStartDoesNothing() {
        BenderState s = new BenderState();
        assertNull(s.cancelCharge(FISTS));
        assertNull(s.chargeStart());
    }

    @Test
    void cancellingAnotherAbilityLeavesTheStartAlone() {
        BenderState s = new BenderState();
        s.stampChargeStart(FISTS, 100);
        assertNull(s.cancelCharge(OTHER));
        assertNull(s.cancelCharge(null));
        assertEquals(new ChargeClock.Start(FISTS, 100), s.chargeStart());
    }

    @Test
    void aSecondCancelIsANoOpSoItCannotRebroadcast() {
        BenderState s = new BenderState();
        s.stampChargeStart(FISTS, 100);
        assertNotNull(s.cancelCharge(FISTS));
        assertNull(s.cancelCharge(FISTS));
    }
}
