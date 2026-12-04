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

/** Plan 3B Task 15: Sand Spout (#11) definitions - ids, variants, tiers, costs, clips, compaction table. */
class SandSpoutDefinitionTest {

    @Test
    void sandSpoutFamilyHasCompaction() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:sand_spout").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.ADEPT, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals(14f, root.chiCost());
        assertEquals(60, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold = the taller, ridden spout");

        Ability compaction = Abilities.REGISTRY.get("avatarbending:sand_spout_compaction").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, compaction.variant());
        assertEquals("avatarbending:sand_spout", compaction.family());
        assertEquals(MasteryTier.ADEPT, compaction.requiredTier());
        assertEquals(10f, compaction.chiCost());
        assertEquals(40, compaction.cooldownTicks());
        assertFalse(compaction.usesCharge());
        Ability sail = Abilities.REGISTRY.get("avatarbending:sand_spout_sail").orElseThrow();
        assertEquals(AbilityVariant.SHIFT, sail.variant());
        assertEquals("avatarbending:sand_spout", sail.family());
        assertEquals(MasteryTier.ADEPT, sail.requiredTier());
        assertEquals(12f, sail.chiCost());
        assertFalse(sail.usesCharge());
        assertEquals("avatarbending:sand_spout_sail",
                Abilities.REGISTRY.resolve("avatarbending:sand_spout", AbilityVariant.SHIFT), "shift = sand sailing");
        assertEquals(SandSpoutSail.CLIP,
                Abilities.ANIMATIONS.get("avatarbending:sand_spout_sail").orElseThrow().release());
    }

    @Test
    void theRootCarriesTheSpiralClipsAndCompactionItsOwn() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:sand_spout").orElseThrow();
        assertEquals(SandSpout.WINDUP_CLIP, root.windup());
        assertEquals(SandSpout.LOOP_CLIP, root.loop());
        assertEquals(SandSpout.RELEASE_CLIP, root.release());
        assertEquals(SandSpoutCompaction.CLIP, root.modifier());
        assertEquals(SandSpoutCompaction.CLIP,
                Abilities.ANIMATIONS.get("avatarbending:sand_spout_compaction").orElseThrow().release());
    }

    @Test
    void sandCompactsIntoSandstone() {
        assertEquals("minecraft:sandstone", EarthConversions.compress("minecraft:sand").orElseThrow());
        assertEquals("minecraft:red_sandstone", EarthConversions.compress("minecraft:red_sand").orElseThrow());
    }
}
