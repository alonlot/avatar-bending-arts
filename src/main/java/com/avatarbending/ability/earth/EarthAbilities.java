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
        // Sand Spout (#11): spout (hold: ridden spout), compaction (R). Not Hung Gar: circular sandbending clips.
        SandSpout spout = new SandSpout();
        SandSpoutCompaction compaction = new SandSpoutCompaction();
        registry.register(spout);
        registry.register(compaction);
        animations.register(spout.id(), new AnimationClipSet(SandSpout.WINDUP_CLIP, SandSpout.LOOP_CLIP,
                SandSpout.RELEASE_CLIP, SandSpoutCompaction.CLIP), SandSpout.STRIKE_SECONDS);
        animations.register(compaction.id(), new AnimationClipSet(SandSpout.WINDUP_CLIP, null,
                SandSpoutCompaction.CLIP, null), SandSpoutCompaction.STRIKE_SECONDS);
    }
}
