package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.core.earth.EarthConversions;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Plan 3B Task 11: Mire (#7) definitions - ids, variants, tiers, costs, clips, what can be mired. */
class MireDefinitionTest {

    @Test
    void mireFamilyHasThickMudAndMudbending() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:mire").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.ADEPT, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(12f, root.chiCost());
        assertEquals(60, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold widens the quicksand patch");

        Ability mud = Abilities.REGISTRY.get("avatarbending:mire_thick_mud").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, mud.variant());
        assertEquals("avatarbending:mire", mud.family());
        assertEquals(MasteryTier.ADEPT, mud.requiredTier());
        assertFalse(mud.usesCharge());

        Ability bolus = Abilities.REGISTRY.get("avatarbending:mire_mudbending").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, bolus.variant());
        assertEquals("avatarbending:mire", bolus.family());
        assertEquals(8f, bolus.chiCost());
        assertEquals(30, bolus.cooldownTicks());
    }

    @Test
    void theRootCarriesTheChurnAndEachVariantItsOwnClip() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:mire").orElseThrow();
        assertEquals(Mire.WINDUP_CLIP, root.windup());
        assertEquals(Mire.CHURN_LOOP_CLIP, root.loop());
        assertEquals(Mire.RELEASE_CLIP, root.release());
        assertEquals(MireThickMud.CLIP, root.modifier());
        assertEquals(MireMudbending.CLIP, Abilities.ANIMATIONS.get("avatarbending:mire_mudbending").orElseThrow().release());
    }

    @Test
    void onlySoilAndSandCanBeMired() {
        for (String id : new String[]{"minecraft:dirt", "minecraft:grass_block", "minecraft:sand", "minecraft:red_sand",
                "minecraft:coarse_dirt", "minecraft:mud", "minecraft:clay"}) {
            assertTrue(EarthConversions.mireable(id), id);
        }
        for (String id : new String[]{"minecraft:stone", "minecraft:deepslate", "minecraft:sandstone",
                "minecraft:cobblestone", EarthConversions.QUICKSAND_ID}) {
            assertFalse(EarthConversions.mireable(id), id);
        }
    }
}
