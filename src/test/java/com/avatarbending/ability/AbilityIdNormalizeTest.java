package com.avatarbending.ability;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Bug: {@code /bending learn fire_fists} answered "Unknown ability" for every move, because
 * registry ids are namespaced and the command looked up the bare name.
 */
class AbilityIdNormalizeTest {

    @Test
    void bareNameGetsTheModNamespace() {
        assertEquals("avatarbending:fire_fists", AbilityRegistry.normalizeId("fire_fists"));
    }

    @Test
    void namespacedIdIsKeptAsTyped() {
        assertEquals("avatarbending:lightning", AbilityRegistry.normalizeId("avatarbending:lightning"));
    }

    @Test
    void caseAndSpacesAreIgnored() {
        assertEquals("avatarbending:fire_whip", AbilityRegistry.normalizeId("  Fire_Whip "));
    }

    @Test
    void everyRegisteredFireAbilityResolvesFromItsBareName() {
        Abilities.bootstrap();
        assertFalse(Abilities.REGISTRY.all().isEmpty());
        for (Ability a : Abilities.REGISTRY.all()) {
            String typed = AbilityRegistry.shortId(a.id());
            assertFalse(typed.contains(":"), "suggestion must be typeable unquoted: " + typed);
            assertTrue(Abilities.REGISTRY.familyRoot(AbilityRegistry.normalizeId(typed)).isPresent(),
                    "bare name does not resolve: " + typed);
        }
    }
}
