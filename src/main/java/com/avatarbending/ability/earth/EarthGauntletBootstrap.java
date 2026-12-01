package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

/**
 * Earth Gauntlet's registrations (one hook line in {@link EarthAbilities#bootstrap}): the root, its
 * R and shift variants, and their Hung Gar clips. Each variant registers its own release clip (the
 * engine plays a variant's own binding: AnimationBinding.animationIdFor).
 */
final class EarthGauntletBootstrap {
    private EarthGauntletBootstrap() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        EarthGauntlet gauntlet = new EarthGauntlet();
        EarthGauntletEarthEtching etching = new EarthGauntletEarthEtching();
        EarthGauntletEarthWriting writing = new EarthGauntletEarthWriting();
        registry.register(gauntlet);
        registry.register(etching);
        registry.register(writing);
        animations.register(gauntlet.id(), new AnimationClipSet(EarthGauntlet.WINDUP_CLIP, EarthGauntlet.CHARGE_LOOP_CLIP,
                EarthGauntlet.RELEASE_CLIP, EarthGauntletEarthEtching.ETCHING_CLIP), EarthGauntlet.STRIKE_SECONDS);
        animations.register(etching.id(), new AnimationClipSet(EarthGauntlet.WINDUP_CLIP, null,
                EarthGauntletEarthEtching.ETCHING_CLIP, null));
        animations.register(writing.id(), new AnimationClipSet(EarthGauntlet.WINDUP_CLIP, null,
                EarthGauntletEarthWriting.WRITING_CLIP, null));
    }
}
