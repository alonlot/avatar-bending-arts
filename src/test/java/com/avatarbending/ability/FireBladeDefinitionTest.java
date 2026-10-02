package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FireBladeDefinitionTest {

    @Test
    void bothMembersAreRegisteredAtAdeptTier() {
        Abilities.bootstrap();
        for (String id : new String[] {"avatarbending:fire_blade", "avatarbending:fire_blade_disc"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.ADEPT, a.requiredTier());
            assertTrue(a.chiCost() > 0f, "an ability must cost chi");
            assertTrue(a.cooldownTicks() > 0);
        }
    }

    @Test
    void theDiscIsTheModifierVariantOfTheBladeFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:fire_blade").orElseThrow();
        Ability disc = Abilities.REGISTRY.get("avatarbending:fire_blade_disc").orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals("avatarbending:fire_blade", root.family());
        assertEquals(AbilityVariant.MODIFIER, disc.variant(), "the spec's R is the modifier variant");
        assertEquals("avatarbending:fire_blade", disc.family());
    }

    @Test
    void theModifierKeyResolvesTheBladeFamilyToTheDisc() {
        Abilities.bootstrap();
        assertEquals("avatarbending:fire_blade_disc",
                Abilities.REGISTRY.resolve("avatarbending:fire_blade", AbilityVariant.MODIFIER));
        assertEquals("avatarbending:fire_blade",
                Abilities.REGISTRY.resolve("avatarbending:fire_blade", AbilityVariant.PRIMARY));
        assertEquals("avatarbending:fire_blade",
                Abilities.REGISTRY.resolve("avatarbending:fire_blade", AbilityVariant.SHIFT),
                "Fire Blade has no shift variant: falls back to the primary");
    }

    @Test
    void onlyTheRootIsOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot("avatarbending:fire_blade"));
        assertFalse(Abilities.REGISTRY.isFamilyRoot("avatarbending:fire_blade_disc"));
    }

    @Test
    void theDiscCostsMoreAndRestsLongerThanTheSlash() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:fire_blade").orElseThrow();
        Ability disc = Abilities.REGISTRY.get("avatarbending:fire_blade_disc").orElseThrow();
        assertTrue(disc.chiCost() > root.chiCost());
        assertTrue(disc.cooldownTicks() > root.cooldownTicks());
    }
}
