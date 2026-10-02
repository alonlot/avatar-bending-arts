package com.avatarbending.core.air;

import org.junit.jupiter.api.Test;

import static com.avatarbending.core.air.SpiritualAwareness.*;
import static org.junit.jupiter.api.Assertions.*;

class SpiritualAwarenessTest {

    @Test
    void calmAttachmentIsAPerfectlyReliableAirbender() {
        Band b = band(CALM_BELOW);
        assertEquals(1f, b.regenMin(), 1e-6f);
        assertEquals(1f, b.regenMax(), 1e-6f);
        assertEquals(1f, b.cooldownMin(), 1e-6f);
        assertEquals(1f, b.cooldownMax(), 1e-6f);
        assertEquals(0f, b.misfireChance(), 1e-6f);
    }

    @Test
    void highAttachmentWidensTheBandRatherThanApplyingAFlatNerf() {
        Band b = band(100f);
        assertTrue(b.regenMax() - b.regenMin() > 0.3f, "'weakened and unreliable': a wide regen band");
        assertTrue(b.cooldownMax() - b.cooldownMin() > 0.5f, "a wide cooldown band");
        assertTrue(b.misfireChance() > 0.4f);
        assertTrue(b.regenMin() > 0f, "never zero: attachment weakens, it never locks away the element");
    }

    @Test
    void theWorstBandIsStrictlyWorseThanAMiddlingOne() {
        assertTrue(band(100f).regenMin() < band(20f).regenMin(), "regen floor drops past the calm line");
        assertTrue(band(100f).regenMin() < band(60f).regenMin());
        assertTrue(band(60f).regenMin() < band(20f).regenMin());
        assertTrue(band(100f).cooldownMax() > band(60f).cooldownMax());
        assertTrue(band(60f).cooldownMax() > band(20f).cooldownMax());
        assertTrue(band(100f).misfireChance() > band(60f).misfireChance());
        assertTrue(band(60f).misfireChance() > band(20f).misfireChance());
    }

    @Test
    void theBandWorsensMonotonicallyWithAttachment() {
        float prevRegen = 2f, prevCd = 0f, prevMisfire = -1f;
        for (int a = 0; a <= 100; a += 10) {
            Band b = band(a);
            assertTrue(b.regenMin() <= prevRegen);
            assertTrue(b.cooldownMax() >= prevCd);
            assertTrue(b.misfireChance() >= prevMisfire);
            prevRegen = b.regenMin();
            prevCd = b.cooldownMax();
            prevMisfire = b.misfireChance();
        }
    }

    @Test
    void samplingSpansTheBandAndSanitisesRolls() {
        Band b = band(80f);
        assertEquals(b.regenMin(), regenMultiplier(80f, 0f), 1e-6f);
        assertEquals(b.regenMax(), regenMultiplier(80f, 1f), 1e-6f);
        assertEquals(b.cooldownMin(), cooldownMultiplier(80f, Float.NaN), 1e-6f);
        assertEquals(b.cooldownMax(), cooldownMultiplier(80f, 7f), 1e-6f);
    }

    @Test
    void onlyChargedAbilitiesMisfireAndChargeScalesTheChance() {
        // Contract pins. Today the "!(charge > 0)" guard is redundant with the arithmetic
        // (chance * min(1, charge) <= 0 for charge 0, negative or NaN, so "roll < that" is false for
        // every roll), so deleting the guard cannot turn these red. They hold the contract if the
        // misfire arithmetic is ever changed. The roll is 0.1, low enough to misfire a full charge.
        assertTrue(misfires(100f, 1f, 0.1f), "precondition: this roll misfires a full charge");
        assertFalse(misfires(100f, 0f, 0.1f), "an uncharged cast never misfires");
        assertFalse(misfires(100f, Float.NaN, 0.1f), "a NaN charge never misfires");
        assertFalse(misfires(100f, -1f, 0.1f), "a negative charge never misfires");
        assertTrue(misfires(100f, 1f, 0.01f));
        float chance = band(100f).misfireChance();
        assertFalse(misfires(100f, 0.5f, chance * 0.6f), "half charge halves the chance");
        assertTrue(misfires(100f, 0.5f, chance * 0.4f));
        assertFalse(misfires(0f, 1f, 0f), "a calm bender never misfires");
    }

    @Test
    void unassistedFlightNeedsZeroAttachmentInEveryCanonSense() {
        assertTrue(canFlyUnassisted(0, 0, FLIGHT_KILL_WINDOW_SECONDS, AirState.TIER_COUNT));
        assertFalse(canFlyUnassisted(1, 0, FLIGHT_KILL_WINDOW_SECONDS, 36), "one valuable carried switches it off");
        assertFalse(canFlyUnassisted(0, 1, FLIGHT_KILL_WINDOW_SECONDS, 36), "one valuable stored switches it off");
        assertFalse(canFlyUnassisted(0, 0, FLIGHT_KILL_WINDOW_SECONDS - 1, 36), "a kill inside the window");
        assertFalse(canFlyUnassisted(0, 0, FLIGHT_KILL_WINDOW_SECONDS, 35), "all thirty-six tiers");
    }

    @Test
    void flightPredicateReadsTheStateOverload() {
        AirState s = new AirState();
        s.setClearedTierCount(36);
        assertTrue(canFlyUnassisted(s, 0, 0), "a never-killed state reads as outside the window");
        AttachmentModel.onKill(s, AttachmentModel.KillKind.MONSTER);
        assertFalse(canFlyUnassisted(s, 0, 0));
    }
}
