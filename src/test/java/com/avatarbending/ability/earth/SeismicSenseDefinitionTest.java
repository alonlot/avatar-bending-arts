package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SeismicSenseDefinitionTest {
    @Test
    void seismicSenseIsAMasterFamily() {
        Abilities.bootstrap();
        Ability sense = Abilities.REGISTRY.get("avatarbending:seismic_sense").orElseThrow();
        assertEquals(MasteryTier.MASTER, sense.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, sense.variant());
        Ability truth = Abilities.REGISTRY.get("avatarbending:seismic_sense_truth_seeing").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, truth.variant());
        assertEquals("avatarbending:seismic_sense", truth.family());
        assertEquals(MasteryTier.MASTER, truth.requiredTier());
        Ability probe = Abilities.REGISTRY.get("avatarbending:seismic_sense_cavity_probe").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, probe.variant());
        assertEquals("avatarbending:seismic_sense", probe.family());
        assertEquals(MasteryTier.MASTER, probe.requiredTier());
    }
}
