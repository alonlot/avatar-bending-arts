package com.avatarbending.ability.earth;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.avatarbending.core.MasteryTier;
import com.avatarbending.primitive.AnimationClipSet;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EarthFistsDefinitionTest {

    @Test
    void earthFistsFamilyIsRegisteredWithItsEarthSmashModifier() {
        Abilities.bootstrap();
        Ability root = Abilities.REGISTRY.get("avatarbending:earth_fists").orElseThrow();
        assertEquals(Element.EARTH, root.element());
        assertEquals(MasteryTier.NOVICE, root.requiredTier());
        assertEquals(AbilityVariant.PRIMARY, root.variant());
        assertEquals("avatarbending:earth_fists", root.family());
        assertEquals(6f, root.chiCost());
        assertEquals(10, root.cooldownTicks());
        assertTrue(root.usesCharge(), "hold-L compression needs the charge");

        Ability smash = Abilities.REGISTRY.get("avatarbending:earth_fists_earth_smash").orElseThrow();
        assertEquals(AbilityVariant.MODIFIER, smash.variant());
        assertEquals("avatarbending:earth_fists", smash.family());
        assertEquals(MasteryTier.NOVICE, smash.requiredTier());
        assertEquals(Element.EARTH, smash.element());
        assertFalse(smash.usesCharge(), "earth smash is a tap");
    }

    @Test
    void theRootCarriesTheSmashAsItsModifierClip() {
        Abilities.bootstrap();
        AnimationClipSet root = Abilities.ANIMATIONS.get("avatarbending:earth_fists").orElseThrow();
        assertEquals(EarthFists.WINDUP_CLIP, root.windup());
        assertEquals(EarthFists.CHARGE_LOOP_CLIP, root.loop());
        assertEquals(EarthFists.RELEASE_CLIP, root.release());
        assertEquals(EarthFistsEarthSmash.SMASH_CLIP, root.modifier());
        AnimationClipSet smash = Abilities.ANIMATIONS.get("avatarbending:earth_fists_earth_smash").orElseThrow();
        assertEquals(EarthFistsEarthSmash.SMASH_CLIP, smash.release());
    }
}
