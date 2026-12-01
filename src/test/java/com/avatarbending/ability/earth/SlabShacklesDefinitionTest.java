package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SlabShacklesDefinitionTest {
    @Test
    void slabShacklesIsAnAdeptFamilyWithTheArmSlabsOnR() {
        Abilities.bootstrap();
        Ability cuffs = Abilities.REGISTRY.get("avatarbending:slab_shackles").orElseThrow();
        assertEquals(MasteryTier.ADEPT, cuffs.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, cuffs.variant());
        assertTrue(cuffs.usesCharge(), "hold L is earth sinking: the primary must take the charge");
        Ability arms = Abilities.REGISTRY.get("avatarbending:slab_shackles_slab_shackles").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, arms.variant());
        assertEquals("avatarbending:slab_shackles", arms.family());
        assertEquals(MasteryTier.ADEPT, arms.requiredTier());
        assertFalse(arms.usesCharge());
    }

    @Test
    void everySlabShacklesInputHasHungGarClips() {
        Abilities.bootstrap();
        var root = Abilities.ANIMATIONS.get("avatarbending:slab_shackles").orElseThrow();
        assertEquals(SlabShackles.WINDUP_CLIP, root.windup());
        assertEquals(SlabShackles.SINK_LOOP_CLIP, root.loop());
        assertEquals(SlabShackles.RELEASE_CLIP, root.release());
        var arms = Abilities.ANIMATIONS.get("avatarbending:slab_shackles_slab_shackles").orElseThrow();
        assertEquals(SlabShacklesSlabShackles.SHACKLES_CLIP, arms.release());
    }
}
