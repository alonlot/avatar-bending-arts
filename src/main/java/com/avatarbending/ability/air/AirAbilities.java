package com.avatarbending.ability.air;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.avatarbending.primitive.AnimationBinding;
import com.avatarbending.server.CastGates;

/**
 * Element-specific registration hook for Air (merge-safety ruling R-MS, as 1D's FireAbilities):
 * the shared Abilities.bootstrap calls this ONE method; each 4B family task appends ONE line.
 * Registration order is the radial wheel's order (spec table order).
 */
public final class AirAbilities {
    private AirAbilities() {}

    public static void bootstrap(AbilityRegistry registry, AnimationBinding animations) {
        CastGates.register(Element.AIR, new AirCastGuard()); // drift E7: channel re-press guard
        // One line per family, appended by Plan 4B Tasks 9-25, then AirFlight (Task 26).
        AirBlast.register(registry, animations);
        AirBall.register(registry, animations);
        AirShield.register(registry, animations);
        AirSwipe.register(registry, animations);
        AirPull.register(registry, animations);
        WindRun.register(registry, animations);
        Aircupressure.register(registry, animations);
        AirScooter.register(registry, animations);
        AirSpout.register(registry, animations);
        AirBlades.register(registry, animations);
        SpiritualProjection.register(registry, animations);
        YangchenSuffocation.register(registry, animations);
        AirBomb.register(registry, animations);
        BreathOfWind.register(registry, animations);
        DirectedFunnel.register(registry, animations);
        Tornado.register(registry, animations);
        ConcussiveWake.register(registry, animations);
        AirLeap.registerPoses(animations);
        AirScooter.registerPoses(animations);
        AirFlight.registerPoses(animations); // Task 26: not abilities, only the pose hooks (keep last)
    }

    /**
     * Registers one technique (root before its variants) and its own clip set with the release
     * clip's strike keyframe (ruling R-AIR-STRIKE, overriding R4B-STRIKE0).
     */
    static AirTechnique add(AbilityRegistry registry, AnimationBinding animations, String id, AirTechnique.Body body) {
        AirTechnique technique = new AirTechnique(AirTuning.of(id), body);
        registry.register(technique);
        animations.register(id, AirClips.of(id), technique.strikeSeconds());
        return technique;
    }
}
