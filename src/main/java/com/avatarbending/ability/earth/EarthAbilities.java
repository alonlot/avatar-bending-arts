package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.server.CastGates;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.MagnetizationBehaviour;
import com.avatarbending.world.earth.RockShoesBehaviour;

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

        // Rock Gloves (#9, Task 13): Dai Li clips; rock shoes and magnetization are timed statuses.
        RockGloves gloves = new RockGloves();
        RockGlovesRockShoes shoes = new RockGlovesRockShoes();
        RockGlovesMagnetization magnetization = new RockGlovesMagnetization();
        registry.register(gloves);
        registry.register(shoes);
        registry.register(magnetization);
        animations.register(gloves.id(), new AnimationClipSet(RockGloves.WINDUP_CLIP, null,
                RockGloves.RELEASE_CLIP, RockGlovesRockShoes.CLIP), RockGloves.STRIKE_SECONDS);
        animations.register(shoes.id(), new AnimationClipSet(RockGloves.WINDUP_CLIP, null,
                RockGlovesRockShoes.CLIP, null));
        animations.register(magnetization.id(), new AnimationClipSet(RockGloves.WINDUP_CLIP, null,
                RockGlovesMagnetization.CLIP, null));
        EarthStatuses.register(EarthStatus.ROCK_SHOES, new RockShoesBehaviour());
        EarthStatuses.register(EarthStatus.MAGNETIZATION, new MagnetizationBehaviour());

        // Seismic Sense (#12, Task 16): stillness clips; the sense is the SEISMIC_SENSE status.
        SeismicSenseToggle sense = new SeismicSenseToggle();
        SeismicSenseTruthSeeing truth = new SeismicSenseTruthSeeing();
        SeismicSenseCavityProbe probe = new SeismicSenseCavityProbe();
        registry.register(sense);
        registry.register(truth);
        registry.register(probe);
        animations.register(sense.id(), new AnimationClipSet(SeismicSenseToggle.WINDUP_CLIP, null,
                SeismicSenseToggle.RELEASE_CLIP, SeismicSenseTruthSeeing.CLIP));
        animations.register(truth.id(), new AnimationClipSet(SeismicSenseToggle.WINDUP_CLIP, null,
                SeismicSenseTruthSeeing.CLIP, null));
        animations.register(probe.id(), new AnimationClipSet(SeismicSenseToggle.WINDUP_CLIP, null,
                SeismicSenseCavityProbe.CLIP, null));
        EarthStatuses.register(EarthStatus.SEISMIC_SENSE, new com.avatarbending.world.earth.SeismicSenseBehaviour());

        // Metalbending (#13, Task 18): the squeeze-then-shove clips; armor and line skating are timed statuses.
        Metalbending metalbending = new Metalbending();
        MetalbendingCreepingMetal creeping = new MetalbendingCreepingMetal();
        MetalbendingMetalArmor metalArmor = new MetalbendingMetalArmor();
        registry.register(metalbending);
        registry.register(creeping);
        registry.register(metalArmor);
        animations.register(metalbending.id(), new AnimationClipSet(Metalbending.WINDUP_CLIP, Metalbending.CHARGE_LOOP_CLIP,
                Metalbending.RELEASE_CLIP, MetalbendingCreepingMetal.CLIP), Metalbending.STRIKE_SECONDS);
        animations.register(creeping.id(), new AnimationClipSet(Metalbending.WINDUP_CLIP, null,
                MetalbendingCreepingMetal.CLIP, null), MetalbendingCreepingMetal.STRIKE_SECONDS);
        animations.register(metalArmor.id(), new AnimationClipSet(Metalbending.WINDUP_CLIP, null,
                MetalbendingMetalArmor.CLIP, null), MetalbendingMetalArmor.STRIKE_SECONDS);
        EarthStatuses.register(EarthStatus.METAL_ARMOR, new com.avatarbending.world.earth.MetalArmorBehaviour());
        EarthStatuses.register(EarthStatus.LINE_SKATING, new com.avatarbending.world.earth.LineSkatingBehaviour());
    }
}
