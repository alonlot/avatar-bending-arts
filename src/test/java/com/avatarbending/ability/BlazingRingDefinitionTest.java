package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BlazingRingDefinitionTest {

    @Test
    void bothVariantsAreRegisteredAtNoviceTier() {
        Abilities.bootstrap();
        for (String id : new String[] {"avatarbending:blazing_ring", "avatarbending:blazing_ring_sun_warrior"}) {
            Ability a = Abilities.REGISTRY.get(id).orElseThrow();
            assertEquals(Element.FIRE, a.element());
            assertEquals(MasteryTier.NOVICE, a.requiredTier(),
                    "the scroll teaches the technique: both members are Novice");
            assertTrue(a.chiCost() > 0f, "an ability must cost chi");
            assertTrue(a.cooldownTicks() > 0);
        }
    }

    @Test
    void theSunWarriorCircleIsTheModifierVariantOfTheRingFamily() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:blazing_ring").orElseThrow();
        Ability sun = Abilities.REGISTRY.get("avatarbending:blazing_ring_sun_warrior").orElseThrow();
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals("avatarbending:blazing_ring", root.family());
        assertEquals(AbilityVariant.MODIFIER, sun.variant(), "the spec's R is the modifier variant");
        assertEquals("avatarbending:blazing_ring", sun.family());
    }

    @Test
    void theModifierKeyResolvesTheRingFamilyToTheCircle() {
        Abilities.bootstrap();
        assertEquals("avatarbending:blazing_ring_sun_warrior",
                Abilities.REGISTRY.resolve("avatarbending:blazing_ring", AbilityVariant.MODIFIER));
        assertEquals("avatarbending:blazing_ring",
                Abilities.REGISTRY.resolve("avatarbending:blazing_ring", AbilityVariant.PRIMARY));
        assertEquals("avatarbending:blazing_ring",
                Abilities.REGISTRY.resolve("avatarbending:blazing_ring", AbilityVariant.SHIFT),
                "Blazing Ring has no shift variant: falls back to the primary");
    }

    @Test
    void onlyTheRootIsOnTheWheel() {
        Abilities.bootstrap();
        assertTrue(Abilities.REGISTRY.isFamilyRoot("avatarbending:blazing_ring"));
        assertFalse(Abilities.REGISTRY.isFamilyRoot("avatarbending:blazing_ring_sun_warrior"));
    }

    @Test
    void theCircleCostsMoreAndRestsLongerThanTheKick() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:blazing_ring").orElseThrow();
        Ability sun = Abilities.REGISTRY.get("avatarbending:blazing_ring_sun_warrior").orElseThrow();
        assertTrue(sun.chiCost() > root.chiCost());
        assertTrue(sun.cooldownTicks() > root.cooldownTicks());
    }
}
