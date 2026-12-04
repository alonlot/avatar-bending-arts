package com.avatarbending.ability;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class AbilityCategoryTest {
    @Test
    void everyFamilyRootHasACategoryAndNoTableEntryIsUnknown() {
        Abilities.bootstrap();
        Set<String> roots = new HashSet<>();
        int count = 0;
        for (Ability a : Abilities.REGISTRY.all()) {
            if (a.variant() != AbilityVariant.PRIMARY) continue;
            count++;
            roots.add(a.translationKey());
            assertNotNull(AbilityCategory.of(a.translationKey()), "no category for " + a.id());
            assertNotNull(AbilityCategory.forAbility(a));
        }
        assertEquals(62, count); // 61 + combustion (fire, lane-combustion)
        for (String path : AbilityCategory.table().keySet()) {
            assertTrue(roots.contains(path), "table names an unknown family: " + path);
        }
        assertEquals(roots.size(), AbilityCategory.table().size());
    }

    @Test
    void masterTierRootsAreGroupedUnderMasterAndOnlyThose() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.all()) {
            if (a.variant() != AbilityVariant.PRIMARY) continue;
            boolean master = a.requiredTier() == MasteryTier.MASTER;
            assertEquals(master, AbilityCategory.forAbility(a) == AbilityCategory.MASTER, a.id());
        }
    }

    @Test
    void namespacedIdsAreAccepted() {
        assertEquals(AbilityCategory.ATTACK, AbilityCategory.of("avatarbending:fire_fists"));
        assertNull(AbilityCategory.of("nope"));
    }
}
