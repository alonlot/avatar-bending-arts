package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;
import com.avatarbending.server.CastGates;
import com.avatarbending.core.earth.EarthStatus;
import com.avatarbending.world.earth.DustSteppingBehaviour;
import com.avatarbending.world.earth.EarthCastGate;
import com.avatarbending.world.earth.EarthStatuses;
import com.avatarbending.world.earth.MagnetizationBehaviour;
import com.avatarbending.world.earth.RockShoesBehaviour;
import com.avatarbending.world.earth.SummonTheStormBehaviour;

/**
 * Registers every earth ability, its Hung Gar animation clips and earth's cast gate (merge safety: earth
 * registrations live here, with ONE hook line in {@code Abilities.bootstrap}). Each family's root
 * is registered before its variants, because the registry validates that a variant's family
 * exists. Lavabending (#14) is built (owner ruling, supersedes P-2).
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
        EarthFists.bindAnimations(animations, fists, smash);
        // Mire (#7): quicksand (+ soft landing; hold: wider), thick mud (R), mudbending (shift).
        Mire mire = new Mire();
        MireThickMud thickMud = new MireThickMud();
        MireMudbending mudbending = new MireMudbending();
        registry.register(mire);
        registry.register(thickMud);
        registry.register(mudbending);
        animations.register(mire.id(), new AnimationClipSet(Mire.WINDUP_CLIP, Mire.CHURN_LOOP_CLIP,
                Mire.RELEASE_CLIP, MireThickMud.CLIP), Mire.STRIKE_SECONDS);
        animations.register(thickMud.id(), new AnimationClipSet(Mire.WINDUP_CLIP, null,
                MireThickMud.CLIP, null), MireThickMud.STRIKE_SECONDS);
        animations.register(mudbending.id(), new AnimationClipSet(Mire.WINDUP_CLIP, null,
                MireMudbending.CLIP, null), MireMudbending.STRIKE_SECONDS);
        // The mud surge (mudbending on a Jing-full release): an animation-only binding the ability starts on the cast.
        animations.register(MireMudSurge.BINDING, new AnimationClipSet(Mire.WINDUP_CLIP, null,
                MireMudSurge.CLIP, null), MireMudSurge.STRIKE_SECONDS);
        // Sand Spout (#11): spout (hold: ridden spout), compaction (R), sail (shift). Not Hung Gar: circular sandbending clips.
        SandSpout spout = new SandSpout();
        SandSpoutCompaction compaction = new SandSpoutCompaction();
        registry.register(spout);
        registry.register(compaction);
        SandSpoutSail sail = new SandSpoutSail();
        registry.register(sail);
        animations.register(sail.id(), new AnimationClipSet(SandSpout.WINDUP_CLIP, null,
                SandSpoutSail.CLIP, null), SandSpoutSail.STRIKE_SECONDS);
        EarthStatuses.register(EarthStatus.SAND_SAILING, new com.avatarbending.world.earth.SandSailingBehaviour());
        animations.register(spout.id(), new AnimationClipSet(SandSpout.WINDUP_CLIP, SandSpout.LOOP_CLIP,
                SandSpout.RELEASE_CLIP, SandSpoutCompaction.CLIP), SandSpout.STRIKE_SECONDS);
        animations.register(compaction.id(), new AnimationClipSet(SandSpout.WINDUP_CLIP, null,
                SandSpoutCompaction.CLIP, null), SandSpoutCompaction.STRIKE_SECONDS);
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
        // Dust Cloud (#10, Task 14): the shimmy and the storm are Hung Gar; dust-stepping is upright.
        DustCloud dustCloud = new DustCloud();
        DustCloudSummonTheStorm storm = new DustCloudSummonTheStorm();
        DustCloudDustStepping dustStepping = new DustCloudDustStepping();
        registry.register(dustCloud);
        registry.register(storm);
        registry.register(dustStepping);
        animations.register(dustCloud.id(), new AnimationClipSet(DustCloud.WINDUP_CLIP, null,
                DustCloud.SHIMMY_CLIP, DustCloudSummonTheStorm.CLIP), DustCloud.FIRST_STAMP_SECONDS);
        animations.register(storm.id(), new AnimationClipSet(DustCloud.WINDUP_CLIP, null,
                DustCloudSummonTheStorm.CLIP, null));
        animations.register(dustStepping.id(), new AnimationClipSet(DustCloudDustStepping.WINDUP_CLIP, null,
                DustCloudDustStepping.CLIP, null));
        EarthStatuses.register(EarthStatus.SUMMON_THE_STORM, new SummonTheStormBehaviour());
        EarthStatuses.register(EarthStatus.DUST_STEPPING, new DustSteppingBehaviour());
        RockColumn.register(registry, animations);

        // Earth Wave (#8, Task 12): ride the wave, outward surge, earth elevator / stair folding.
        EarthWave wave = new EarthWave();
        EarthWaveOutwardSurge surge = new EarthWaveOutwardSurge();
        EarthWaveEarthElevator elevator = new EarthWaveEarthElevator();
        registry.register(wave);
        registry.register(surge);
        registry.register(elevator);
        animations.register(wave.id(), new AnimationClipSet(EarthWave.WINDUP_CLIP, EarthWave.CHARGE_LOOP_CLIP,
                EarthWave.RELEASE_CLIP, EarthWaveOutwardSurge.SURGE_CLIP), EarthWave.STRIKE_SECONDS);
        animations.register(surge.id(), new AnimationClipSet(EarthWave.WINDUP_CLIP, null,
                EarthWaveOutwardSurge.SURGE_CLIP, null), EarthWaveOutwardSurge.STRIKE_SECONDS);
        animations.register(elevator.id(), new AnimationClipSet(EarthWave.WINDUP_CLIP, null,
                EarthWaveEarthElevator.ELEVATOR_CLIP, EarthWaveEarthElevator.FOLD_CLIP), EarthWaveEarthElevator.STRIKE_SECONDS);
        // Plan 3B Task 10: Slab Shackles (#6) - rock cuffs / earth sinking (hold) / slab shackles (R).
        SlabShacklesBootstrap.register(registry, animations);
        EarthquakeStomp.register(registry, animations);
        // Plan 3B Task 8: Earth Gauntlet (#4) - gauntlet / both gauntlets (hold) / earth etching (R) / earth writing (shift).
        EarthGauntletBootstrap.register(registry, animations);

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
        // Plan 3B Task 19: Earth Armor (#15) - earth armor (L), earth tunneling (R), meteor fall (shift).
        EarthArmorBootstrap.register(registry, animations);
        LavabendingBootstrap.register(registry, animations);
    }
}
