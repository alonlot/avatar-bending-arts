package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

/**
 * Slab Shackles' registrations (one hook line in {@link EarthAbilities#bootstrap}, so parallel
 * families never edit the same lines): the root and its R modifier, and their Hung Gar clips.
 */
final class SlabShacklesBootstrap {
    private SlabShacklesBootstrap() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        SlabShackles cuffs = new SlabShackles();
        SlabShacklesSlabShackles arms = new SlabShacklesSlabShackles();
        registry.register(cuffs);
        registry.register(arms);
        animations.register(cuffs.id(), new AnimationClipSet(SlabShackles.WINDUP_CLIP, SlabShackles.SINK_LOOP_CLIP,
                SlabShackles.RELEASE_CLIP, SlabShacklesSlabShackles.SHACKLES_CLIP), SlabShackles.STRIKE_SECONDS);
        animations.register(arms.id(), new AnimationClipSet(SlabShackles.WINDUP_CLIP, null,
                SlabShacklesSlabShackles.SHACKLES_CLIP, null), SlabShacklesSlabShackles.STRIKE_SECONDS);
    }
}
