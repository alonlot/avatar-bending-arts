package com.avatarbending.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Server-authoritative charge (Plan 1C Task 5, amendment C / ruling P12). */
class ChargeClockTest {

    private static final String FISTS = "avatarbending:fire_fists";
    private static final String OTHER = "avatarbending:fire_whip";
    private static final int MAX = ChargeClock.MAX_CHARGE_TICKS;

    @Test
    void maxChargeTicksIsThirty() {
        assertEquals(30, MAX);
    }

    @Test
    void noStartMeansZeroCharge() {
        assertEquals(0f, ChargeClock.chargeAt(null, FISTS, 1000));
    }

    @Test
    void startForAnotherAbilityMeansZeroCharge() {
        var start = new ChargeClock.Start(OTHER, 100);
        assertEquals(0f, ChargeClock.chargeAt(start, FISTS, 100 + MAX * 2));
    }

    @Test
    void nullAbilityIdMeansZeroCharge() {
        assertEquals(0f, ChargeClock.chargeAt(new ChargeClock.Start(FISTS, 0), null, MAX));
    }

    @Test
    void releaseOnTheSameTickIsZero() {
        assertEquals(0f, ChargeClock.chargeAt(new ChargeClock.Start(FISTS, 500), FISTS, 500));
    }

    @Test
    void chargeRisesLinearlyWithElapsedServerTicks() {
        var start = new ChargeClock.Start(FISTS, 1000);
        assertEquals(1f / MAX, ChargeClock.chargeAt(start, FISTS, 1001), 1e-6);
        assertEquals(0.5f, ChargeClock.chargeAt(start, FISTS, 1000 + MAX / 2), 1e-6);
        assertEquals((MAX - 1) / (float) MAX, ChargeClock.chargeAt(start, FISTS, 1000 + MAX - 1), 1e-6);
    }

    @Test
    void chargeReachesOneAtMaxTicksAndCapsThere() {
        var start = new ChargeClock.Start(FISTS, 1000);
        assertEquals(1f, ChargeClock.chargeAt(start, FISTS, 1000 + MAX));
        assertEquals(1f, ChargeClock.chargeAt(start, FISTS, 1000 + MAX * 50));
    }

    @Test
    void negativeElapsedIsZeroNotNegative() {
        // A start stamped "in the future" (e.g. a tick counter that went backwards) must never
        // produce a negative charge, which would make cost = chiCost * (1 + charge) a discount.
        var start = new ChargeClock.Start(FISTS, 2000);
        assertEquals(0f, ChargeClock.chargeAt(start, FISTS, 1990));
        assertEquals(0f, ChargeClock.chargeAt(start, FISTS, 0));
    }

    @Test
    void clockWrapFromMaxIntToMinIntStillMeasuresElapsedTicks() {
        // MinecraftServer#getTickCount() is an int that overflows after ~3.4 years of uptime.
        var start = new ChargeClock.Start(FISTS, Integer.MAX_VALUE - 4);
        int now = Integer.MIN_VALUE + 10; // 15 ticks later, across the wrap
        assertEquals(15f / MAX, ChargeClock.chargeAt(start, FISTS, now), 1e-6);

        var nearWrap = new ChargeClock.Start(FISTS, Integer.MAX_VALUE);
        assertEquals(1f, ChargeClock.chargeAt(nearWrap, FISTS, Integer.MIN_VALUE + MAX - 1));
    }

    @Test
    void clockWrapDoesNotTurnATinyNegativeIntoAFullCharge() {
        var start = new ChargeClock.Start(FISTS, Integer.MIN_VALUE + 2);
        assertEquals(0f, ChargeClock.chargeAt(start, FISTS, Integer.MAX_VALUE - 2));
    }

    // ---- BenderState's transient charge start ---------------------------------------------

    @Test
    void benderStateStartsWithNoChargeStart() {
        assertNull(new BenderState().chargeStart());
    }

    @Test
    void stampReplacesAnyPreviousStart() {
        BenderState state = new BenderState();
        state.stampChargeStart(OTHER, 10);
        state.stampChargeStart(FISTS, 20);
        assertEquals(new ChargeClock.Start(FISTS, 20), state.chargeStart());
    }

    @Test
    void clearRemovesTheStart() {
        BenderState state = new BenderState();
        state.stampChargeStart(FISTS, 20);
        state.clearChargeStart();
        assertNull(state.chargeStart());
    }

    @Test
    void chargeStartIsNotPersistedOrSynced() {
        BenderState state = new BenderState();
        state.awaken(Element.FIRE);
        state.learn(FISTS, Element.FIRE, MasteryTier.NOVICE);
        state.stampChargeStart(FISTS, 77);

        var written = BenderCodec.write(state);
        for (Object value : written.values()) {
            assertFalse(String.valueOf(value).contains("77"),
                    "the charge start tick must not appear anywhere in the persisted/synced form");
        }
        BenderData holder = new BenderData();
        holder.state().awaken(Element.FIRE);
        holder.state().stampChargeStart(FISTS, 77);
        BenderData restored = new BenderData();
        restored.deserializeNBT(holder.serializeNBT());
        assertNull(restored.state().chargeStart(),
                "an NBT round trip (save, respawn clone, client sync) must drop the charge start");
    }
}
