package com.avatarbending.ability;

import com.avatarbending.ability.fire.FireAbilities;
import com.avatarbending.ability.fire.FireFists;
import com.avatarbending.ability.fire.FireFistsAnimation;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.primitive.AnimationClipSet;

public final class Abilities {
    public static final AbilityRegistry REGISTRY = new AbilityRegistry();
    public static final FireFists FIRE_FISTS = new FireFists();
    /** Ability id -> its windup/loop/release/modifier clip names (Plan 1C). */
    public static final AnimationBinding ANIMATIONS = new AnimationBinding();

    private static boolean bootstrapped = false;

    private Abilities() {}

    public static synchronized void bootstrap() {
        if (bootstrapped) return;
        REGISTRY.register(FIRE_FISTS);
        ANIMATIONS.register(FIRE_FISTS.id(), new AnimationClipSet(
                "avatarbending:fire_fists_windup",
                "avatarbending:fire_fists_charge_loop",
                "avatarbending:fire_fists_release",
                null),
                FireFistsAnimation.STRIKE_SECONDS);
        FireAbilities.bootstrap(REGISTRY, ANIMATIONS); // ruling R-MS: all other fire abilities
        com.avatarbending.ability.water.WaterAbilities.registerAll(REGISTRY); // Phase 2 water
        com.avatarbending.ability.water.WaterAnimations.registerAll(ANIMATIONS); // water Tai Chi clips
        com.avatarbending.ability.earth.EarthAbilities.bootstrap(REGISTRY, ANIMATIONS); // Phase 3 earth
        com.avatarbending.ability.air.AirAbilities.bootstrap(REGISTRY, ANIMATIONS); // Plan 4B (R-MS)
        bootstrapped = true;
    }
}
