package com.avatarbending.ability.fire;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.primitive.AnimationBinding;

/**
 * Element-specific registration hook for Fire (ruling R-MS): the shared {@code Abilities.bootstrap}
 * calls this ONE method, and each fire ability adds ONE line here, so six plans merging into master
 * never fight over the shared registry file. Fire Fists (the original ability) is still registered
 * by {@code Abilities.bootstrap} itself.
 *
 * <p>Convention: every fire ability class exposes
 * {@code static void register(AbilityRegistry registry, AnimationBinding animations)} which
 * registers the family root, its variants and its animation clip set.
 */
public final class FireAbilities {
    private FireAbilities() {}

    public static void bootstrap(AbilityRegistry registry, AnimationBinding animations) {
        // One line per ability, appended by each ability task:
        FireStream.register(registry, animations);
        FlameKnives.register(registry, animations);
        FireBlade.register(registry, animations);
        BlazingRing.register(registry, animations);
        FireballBarrage.register(registry, animations);
        FireWhip.register(registry, animations);
        FlameShield.register(registry, animations);
        LegForms.register(registry, animations);
        FlameCharge.register(registry, animations);
        JetPropulsion.register(registry, animations);
        FireBreathing.register(registry, animations);
        Lightning.register(registry, animations);
        Combustion.register(registry, animations);
    }
}
