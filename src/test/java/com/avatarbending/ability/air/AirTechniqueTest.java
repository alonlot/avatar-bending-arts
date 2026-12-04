package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationPhase;
import com.avatarbending.server.CastGates;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AirTechniqueTest {
    @Test
    void aTechniqueIsExactlyItsRosterRow() {
        AirTuning.Entry kick = AirTuning.of("avatarbending:air_blast_kick");
        AirTechnique t = new AirTechnique(kick, c -> {});
        assertEquals(kick.id(), t.id());
        assertEquals(Element.AIR, t.element());
        assertEquals(kick.tier(), t.requiredTier());
        assertEquals(kick.chi(), t.chiCost());
        assertEquals(kick.cooldown(), t.cooldownTicks());
        assertEquals("avatarbending:air_blast", t.family());
        assertEquals(AbilityVariant.MODIFIER, t.variant());
        assertEquals("air_blast_kick", t.translationKey());
        assertTrue(t.offensive(), "a kick ends the passive state");
    }

    @Test
    void usesChargeIsTheChargedColumn() {
        // Drift E1: the engine zeroes the charge of any ability that does not declare it.
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            assertEquals(e.charged(), new AirTechnique(e, c -> {}).usesCharge(), e.id());
        }
        assertFalse(new AirTechnique(AirTuning.of("avatarbending:directed_funnel_aim"), c -> {}).usesCharge());
    }

    @Test
    void addRegistersTheTechniqueAndItsOwnReleaseClipStrikingOnTheKeyframe() {
        AbilityRegistry registry = new AbilityRegistry();
        AnimationBinding animations = new AnimationBinding();
        AirAbilities.add(registry, animations, "avatarbending:air_blast", c -> {});
        AirTechnique kick = AirAbilities.add(registry, animations, "avatarbending:air_blast_kick", c -> {});
        assertEquals("avatarbending:air_blast_kick",
                registry.resolve("avatarbending:air_blast", AbilityVariant.MODIFIER));
        assertEquals("avatarbending:air_blast_kick_release",
                animations.clipFor("avatarbending:air_blast_kick", AnimationPhase.RELEASE).orElseThrow(),
                "the variant's release clip is keyed by the variant's id (R4B-ANIM)");
        // R-AIR-STRIKE (overrides R4B-STRIKE0): 0.2 s into air_blast_kick_release = 4 ticks (fight feel 2.4).
        assertEquals(4, animations.strikeTicks("avatarbending:air_blast_kick"));
        assertEquals(kick.strikeTicks(), animations.strikeTicks("avatarbending:air_blast_kick"));
        assertEquals(3, animations.strikeTicks("avatarbending:air_blast"));
    }

    @Test
    void everyTechniqueHasAPositiveStrike() {
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            assertTrue(new AirTechnique(e, c -> {}).strikeTicks() > 0, e.id());
        }
    }

    @Test
    void bootstrapRegistersTheAirCastGate() {
        CastGates.Gate before = CastGates.unregister(Element.AIR);
        try {
            AirAbilities.bootstrap(new AbilityRegistry(), new AnimationBinding());
            CastGates.Gate gate = CastGates.unregister(Element.AIR);
            assertInstanceOf(AirCastGuard.class, gate, "drift E7: the channel re-press guard gate");
        } finally {
            CastGates.restore(Element.AIR, before);
        }
    }
}
