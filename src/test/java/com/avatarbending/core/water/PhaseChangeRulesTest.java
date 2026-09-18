package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class PhaseChangeRulesTest {
    @Test
    void noviceFreezeIsSlowBrittleAndShort() {
        PhaseChangeRules.Freeze f = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        assertEquals(20, f.setTicks());
        assertEquals(600, f.lifetimeTicks());
        assertEquals(1.0f, f.brittleness(), 1e-6f);
    }

    @Test
    void phaseChangeMakesItInstantAtAnyTier() {
        for (MasteryTier tier : MasteryTier.values()) {
            PhaseChangeRules.Freeze f = PhaseChangeRules.freezeFor(tier, true);
            assertEquals(0, f.setTicks(), tier.name());
            assertEquals(PhaseChangeRules.PHASE_CHANGE_FREEZE, f);
        }
    }

    @Test
    void higherTiersFreezeFasterTougherAndLonger() {
        PhaseChangeRules.Freeze n = PhaseChangeRules.freezeFor(MasteryTier.NOVICE, false);
        PhaseChangeRules.Freeze a = PhaseChangeRules.freezeFor(MasteryTier.ADEPT, false);
        PhaseChangeRules.Freeze m = PhaseChangeRules.freezeFor(MasteryTier.MASTER, false);
        assertTrue(n.setTicks() > a.setTicks() && a.setTicks() > m.setTicks() && m.setTicks() > 0);
        assertTrue(n.lifetimeTicks() < a.lifetimeTicks() && a.lifetimeTicks() < m.lifetimeTicks());
        assertTrue(n.brittleness() > a.brittleness() && a.brittleness() > m.brittleness());
    }

    @Test
    void nullTierIsTreatedAsNovice() {
        assertEquals(PhaseChangeRules.NOVICE_FREEZE, PhaseChangeRules.freezeFor(null, false));
    }

    @Test
    void counterPhaseIsMasterTechniqueOnly() {
        assertTrue(PhaseChangeRules.canCounterPhase(true));
        assertFalse(PhaseChangeRules.canCounterPhase(false));
    }
}
