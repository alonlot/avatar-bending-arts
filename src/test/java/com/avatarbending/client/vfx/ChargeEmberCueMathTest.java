package com.avatarbending.client.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChargeEmberCueMathTest {
    @Test
    void fistsOrbGrowsToAboutHeadSizeAtFullCharge() {
        assertTrue(ChargeEmberCue.fistsOrbRadius(0f) < 0.15f);
        assertEquals(0.8f, ChargeEmberCue.fistsOrbRadius(1f), 1e-4f);
        assertTrue(ChargeEmberCue.fistsOrbRadius(0.5f) > ChargeEmberCue.fistsOrbRadius(0.2f));
        assertEquals(ChargeEmberCue.fistsOrbRadius(1f), ChargeEmberCue.fistsOrbRadius(5f), 1e-6f);
    }

    @Test
    void ringEmbersCircleTheOrbAndTurnWithTime() {
        double r = 0.4;
        for (int tick = 0; tick < 40; tick++) {
            for (int i = 0; i < 5; i++) {
                double[] o = ChargeEmberCue.ringOffset(r, i, 5, tick);
                double flat = Math.hypot(o[0], o[2]);
                assertTrue(flat >= r && flat <= r * 1.5 + 1e-9, "ring radius " + flat);
                assertTrue(Math.abs(o[1]) <= r * 1.5 * 0.55 + 1e-9);
            }
        }
        double[] a = ChargeEmberCue.ringOffset(r, 0, 5, 0), b = ChargeEmberCue.ringOffset(r, 0, 5, 1);
        assertNotEquals(a[0], b[0], 1e-6);
    }

    @Test
    void theGatherGlowOutlivesTheChargeToTheStrikeBeat() {
        com.avatarbending.ability.Abilities.bootstrap();
        for (String id : new String[] {"avatarbending:fire_fists", "avatarbending:lightning", "avatarbending:fire_stream"}) {
            int strike = com.avatarbending.ability.Abilities.ANIMATIONS.strikeTicks(id);
            assertTrue(ChargeEmberCue.afterglowTicks(id) > strike, id + ": glow lit through the strike tick");
            assertTrue(strike <= 4, id + ": the fire is out within 4 ticks of the release (was 6-8)");
        }
    }
}
