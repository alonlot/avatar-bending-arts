package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

/**
 * Registers every earth ability and its Hung Gar animation clips (merge safety: earth
 * registrations live here, with ONE hook line in {@code Abilities.bootstrap}). Each family's root
 * is registered before its variants, because the registry validates that a variant's family
 * exists. Lavabending is not registered (P-2).
 */
public final class EarthAbilities {
    private EarthAbilities() {}

    public static void bootstrap(AbilityRegistry registry, AnimationBinding animations) {
        EarthFists fists = new EarthFists();
        EarthFistsEarthSmash smash = new EarthFistsEarthSmash();
        registry.register(fists);
        registry.register(smash);
        animations.register(fists.id(), new AnimationClipSet(EarthFists.WINDUP_CLIP, EarthFists.CHARGE_LOOP_CLIP,
                EarthFists.RELEASE_CLIP, EarthFistsEarthSmash.SMASH_CLIP), EarthFists.STRIKE_SECONDS);
        animations.register(smash.id(), new AnimationClipSet(EarthFists.WINDUP_CLIP, null,
                EarthFistsEarthSmash.SMASH_CLIP, null), EarthFistsEarthSmash.STRIKE_SECONDS);
    }
}
