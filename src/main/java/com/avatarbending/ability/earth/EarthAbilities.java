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
        EarthWall wall = new EarthWall();
        EarthWallRockShield shield = new EarthWallRockShield();
        EarthWallEarthShelter shelter = new EarthWallEarthShelter();
        registry.register(wall);
        registry.register(shield);
        registry.register(shelter);
        animations.register(wall.id(), new AnimationClipSet(EarthWall.WINDUP_CLIP, EarthWall.CHARGE_LOOP_CLIP,
                EarthWall.RELEASE_CLIP, EarthWallRockShield.SHIELD_CLIP), EarthWall.STRIKE_SECONDS);
        animations.register(shield.id(), new AnimationClipSet(EarthWall.WINDUP_CLIP, null,
                EarthWallRockShield.SHIELD_CLIP, EarthWallRockShield.HURL_CLIP), EarthWallRockShield.STRIKE_SECONDS);
        animations.register(shelter.id(), new AnimationClipSet(EarthWall.WINDUP_CLIP, null,
                EarthWallEarthShelter.SHELTER_CLIP, null), EarthWallEarthShelter.STRIKE_SECONDS);
    }
}
