package com.avatarbending.ability.earth;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.earth.EarthRules;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

/** Registers Lavabending (#14): the lava disc / lava column root, the lava moat (R) and cool to stone (shift). */
final class LavabendingBootstrap {
    private LavabendingBootstrap() {}

    static void register(AbilityRegistry registry, AnimationBinding animations) {
        Lavabending root = new Lavabending();
        LavabendingLavaMoat moat = new LavabendingLavaMoat();
        LavabendingCoolToStone cool = new LavabendingCoolToStone();
        registry.register(root);
        registry.register(moat);
        registry.register(cool);
        animations.register(root.id(), new AnimationClipSet(Lavabending.WINDUP_CLIP, Lavabending.CHARGE_LOOP_CLIP,
                Lavabending.RELEASE_CLIP, LavabendingLavaMoat.CLIP), Lavabending.STRIKE_SECONDS);
        animations.register(moat.id(), new AnimationClipSet(Lavabending.WINDUP_CLIP, null,
                LavabendingLavaMoat.CLIP, null), LavabendingLavaMoat.STRIKE_SECONDS);
        animations.register(cool.id(), new AnimationClipSet(Lavabending.WINDUP_CLIP, null,
                LavabendingCoolToStone.CLIP, null), LavabendingCoolToStone.STRIKE_SECONDS);
        animations.registerChargedRelease(root.id(), Lavabending.COLUMN_CLIP, EarthRules.HOLD_THRESHOLD);
    }
}
