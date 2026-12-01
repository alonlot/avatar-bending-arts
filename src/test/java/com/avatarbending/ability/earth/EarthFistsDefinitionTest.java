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

    /**
     * Earth smash casts no VfxSpec through its context, so the release path falls back to a RELEASE
     * phase; that phase must resolve to the smash's OWN chop clip (animationIdFor names the variant),
     * not the family root's punch.
     */
    @Test
    void theSmashCastResolvesToItsOwnReleaseClipWithoutAnyEmissionWorkaround() {
        Abilities.bootstrap();
        String root = "avatarbending:earth_fists";
        String smash = "avatarbending:earth_fists_earth_smash";
        assertEquals(com.avatarbending.primitive.AnimationPhase.RELEASE,
                com.avatarbending.primitive.CastAnimationRules.phaseAfterRelease(true, false));
        assertEquals(smash, Abilities.ANIMATIONS.animationIdFor(smash, root));
        assertEquals(EarthFistsEarthSmash.SMASH_CLIP, Abilities.ANIMATIONS.clipFor(
                Abilities.ANIMATIONS.animationIdFor(smash, root),
                Abilities.ANIMATIONS.releasePhase(smash, 0f)).orElseThrow());
        assertEquals(EarthFists.RELEASE_CLIP, Abilities.ANIMATIONS.clipFor(root,
                com.avatarbending.primitive.AnimationPhase.RELEASE).orElseThrow(), "the root keeps its punch");
    }
}
