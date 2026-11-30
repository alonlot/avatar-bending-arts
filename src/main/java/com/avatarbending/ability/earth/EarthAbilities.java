package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.server.CastGates;
import com.avatarbending.world.earth.EarthCastGate;

/**
 * Registers every earth ability, its Hung Gar animation clips and earth's cast gate (merge safety: earth
 * registrations live here, with ONE hook line in {@code Abilities.bootstrap}). Each family's root
 * is registered before its variants, because the registry validates that a variant's family
 * exists. Lavabending is not registered (P-2).
 */
public final class EarthAbilities {
    private EarthAbilities() {}

    public static void bootstrap(AbilityRegistry registry, AnimationBinding animations) {
        // Earth's cast-time passives: metal enclosure, surveyors' chains, neutral jing (3B Task 5).
        CastGates.register(Element.EARTH, EarthCastGate.INSTANCE);
        EarthFists fists = new EarthFists();
        EarthFistsEarthSmash smash = new EarthFistsEarthSmash();
        registry.register(fists);
        registry.register(smash);
        animations.register(fists.id(), new AnimationClipSet(EarthFists.WINDUP_CLIP, EarthFists.CHARGE_LOOP_CLIP,
                EarthFists.RELEASE_CLIP, EarthFistsEarthSmash.SMASH_CLIP), EarthFists.STRIKE_SECONDS);
        animations.register(smash.id(), new AnimationClipSet(EarthFists.WINDUP_CLIP, null,
                EarthFistsEarthSmash.SMASH_CLIP, null), EarthFistsEarthSmash.STRIKE_SECONDS);
        // Plan 3B Task 10: Slab Shackles (#6) - rock cuffs / earth sinking (hold) / slab shackles (R).
        SlabShacklesBootstrap.register(registry, animations);
        // Plan 3B Task 8: Earth Gauntlet (#4) - gauntlet / both gauntlets (hold) / earth etching (R) / earth writing (shift).
        EarthGauntletBootstrap.register(registry, animations);
    }
}
