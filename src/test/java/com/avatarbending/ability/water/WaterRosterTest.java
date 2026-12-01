package com.avatarbending.ability.water;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.WaterAbilityIds;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** All 16 families / 47 ids registered exactly as the architecture contract's table says. */
class WaterRosterTest {
    @Test
    void everyFamilyAndVariantIsRegisteredWithTheContractTier() {
        Abilities.bootstrap();
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            String root = WaterAbilityIds.id(f.root());
            check(root, root, AbilityVariant.PRIMARY, f);
            check(WaterAbilityIds.id(f.modifier()), root, AbilityVariant.MODIFIER, f);
            if (f.shift() != null) check(WaterAbilityIds.id(f.shift()), root, AbilityVariant.SHIFT, f);
        }
        long water = Abilities.REGISTRY.all().stream().filter(a -> a.element() == Element.WATER).count();
        assertEquals(47, water, "exactly 47 waterbending ids");
        assertEquals(16, Abilities.REGISTRY.familyRoots(Element.WATER).size(), "16 family roots on the wheel");
    }

    private static void check(String id, String root, AbilityVariant variant, WaterAbilityIds.Family f) {
        Ability a = Abilities.REGISTRY.get(id).orElseThrow(() -> new AssertionError("missing " + id));
        assertEquals(Element.WATER, a.element(), id);
        assertEquals(f.tier(), a.requiredTier(), id);
        assertEquals(root, a.family(), id);
        assertEquals(variant, a.variant(), id);
        assertTrue(a.chiCost() > 0 && a.cooldownTicks() > 0, id + " costs chi and has a cooldown");
    }

    @Test
    void chordsResolveToTheRightVariantAndBloodbendingShiftFallsBack() {
        Abilities.bootstrap();
        assertEquals("avatarbending:water_whip_ice",
                Abilities.REGISTRY.resolve("avatarbending:water_whip", AbilityVariant.MODIFIER));
        assertEquals("avatarbending:water_whip_kick",
                Abilities.REGISTRY.resolve("avatarbending:water_whip", AbilityVariant.SHIFT));
        assertEquals("avatarbending:bloodbending",
                Abilities.REGISTRY.resolve("avatarbending:bloodbending", AbilityVariant.SHIFT));
    }
}
