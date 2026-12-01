package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetalbendingDefinitionTest {
    @Test
    void metalbendingIsAMasterFamilyOfThree() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:metalbending").orElseThrow();
        assertEquals(MasteryTier.MASTER, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertTrue(root.usesCharge(), "hold = the ironshard cloud");
        Ability creep = Abilities.REGISTRY.get("avatarbending:metalbending_creeping_metal").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, creep.variant());
        assertEquals("avatarbending:metalbending", creep.family());
        Ability armor = Abilities.REGISTRY.get("avatarbending:metalbending_metal_armor").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, armor.variant());
        assertEquals("avatarbending:metalbending", armor.family());
    }

    @Test
    void theClientWaitsForTheShoveBeatOfEachClip() {
        Abilities.bootstrap();
        assertEquals(Metalbending.STRIKE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:metalbending"));
        assertEquals(MetalbendingCreepingMetal.SQUEEZE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:metalbending_creeping_metal"));
        assertEquals(MetalbendingMetalArmor.SQUEEZE_TICKS, Abilities.ANIMATIONS.strikeTicks("avatarbending:metalbending_metal_armor"));
    }
}
