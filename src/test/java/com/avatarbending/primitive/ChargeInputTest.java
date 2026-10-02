package com.avatarbending.primitive;

import com.avatarbending.primitive.ChargeInput.Action;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChargeInputTest {

    private static final int MAX = 30;

    /** tick(playerPresent, screenOpen, bendDown) */
    private static Action down(ChargeInput in) { return in.tick(true, false, true); }
    private static Action up(ChargeInput in) { return in.tick(true, false, false); }

    @Test
    void idleWithKeyUpDoesNothing() {
        ChargeInput in = new ChargeInput(MAX);
        assertEquals(Action.NONE, up(in));
        assertFalse(in.isCharging());
    }

    @Test
    void firstTickDownBeginsExactlyOnce() {
        ChargeInput in = new ChargeInput(MAX);
        assertEquals(Action.BEGIN, down(in));
        assertTrue(in.isCharging());
        for (int i = 0; i < 50; i++) assertEquals(Action.NONE, down(in));
    }

    @Test
    void tapReleasesWithOneTickOfCharge() {
        ChargeInput in = new ChargeInput(MAX);
        down(in);
        assertEquals(Action.RELEASE, up(in));
        assertEquals(1f / MAX, in.releasedCharge(), 1e-6);
        assertFalse(in.isCharging());
        assertEquals(Action.NONE, up(in), "a release is reported once");
    }

    @Test
    void holdCapsAtFullCharge() {
        ChargeInput in = new ChargeInput(MAX);
        for (int i = 0; i < MAX * 3; i++) down(in);
        assertEquals(Action.RELEASE, up(in));
        assertEquals(1f, in.releasedCharge());
    }

    @Test
    void screenOpeningMidHoldAbandonsAndNeverReleases() {
        // Minecraft.setScreen calls KeyMapping.releaseAll(), so BEND reads "up" the moment any
        // screen opens. That must be an ABANDON (no CUseAbilityPacket), not a RELEASE.
        ChargeInput in = new ChargeInput(MAX);
        down(in);
        down(in);
        assertEquals(Action.ABANDON, in.tick(true, true, false));
        assertFalse(in.isCharging());
        assertEquals(Action.NONE, in.tick(true, true, false));
        assertEquals(Action.NONE, up(in), "closing the screen with the key up must not release");
    }

    @Test
    void screenOpenWhileKeyStillReadsDownAlsoAbandons() {
        ChargeInput in = new ChargeInput(MAX);
        down(in);
        assertEquals(Action.ABANDON, in.tick(true, true, true));
    }

    @Test
    void screenOpenWhenNotChargingDoesNothingAndNeverBegins() {
        ChargeInput in = new ChargeInput(MAX);
        assertEquals(Action.NONE, in.tick(true, true, true));
        assertFalse(in.isCharging());
    }

    @Test
    void afterAbandonANewPressBeginsAFreshHold() {
        ChargeInput in = new ChargeInput(MAX);
        for (int i = 0; i < 20; i++) down(in);
        in.tick(true, true, false);
        assertEquals(Action.BEGIN, down(in));
        assertEquals(Action.RELEASE, up(in));
        assertEquals(1f / MAX, in.releasedCharge(), 1e-6, "held ticks reset on abandon");
    }

    @Test
    void noPlayerResetsSilently() {
        ChargeInput in = new ChargeInput(MAX);
        down(in);
        assertEquals(Action.NONE, in.tick(false, false, false));
        assertFalse(in.isCharging());
        assertEquals(Action.NONE, up(in));
    }

    @Test
    void rejectsNonPositiveMax() {
        assertThrows(IllegalArgumentException.class, () -> new ChargeInput(0));
    }
}
