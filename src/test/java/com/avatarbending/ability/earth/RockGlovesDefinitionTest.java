package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RockGlovesDefinitionTest {
    @Test
    void rockGlovesFamilyHasShoesAndMagnetization() {
        Abilities.bootstrap();
        Ability gloves = Abilities.REGISTRY.get("avatarbending:rock_gloves").orElseThrow();
        assertEquals(MasteryTier.ADEPT, gloves.requiredTier());
        assertEquals(12f, gloves.chiCost());
        assertEquals(40, gloves.cooldownTicks());
        Ability shoes = Abilities.REGISTRY.get("avatarbending:rock_gloves_rock_shoes").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, shoes.variant());
        assertEquals("avatarbending:rock_gloves", shoes.family());
        assertEquals(MasteryTier.ADEPT, shoes.requiredTier());
        assertEquals(180, shoes.cooldownTicks());
        Ability mag = Abilities.REGISTRY.get("avatarbending:rock_gloves_magnetization").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, mag.variant());
        assertEquals("avatarbending:rock_gloves", mag.family());
        assertEquals(MasteryTier.ADEPT, mag.requiredTier());
        assertEquals(190, mag.cooldownTicks());
    }
}
