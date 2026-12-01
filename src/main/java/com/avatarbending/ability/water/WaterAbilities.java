package com.avatarbending.ability.water;

import com.avatarbending.ability.AbilityRegistry;
import com.avatarbending.core.Element;
import com.avatarbending.server.CastGates;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers every waterbending ability (merge safety: water's own registration class, called by
 * ONE line in {@code Abilities.bootstrap()}) and water's cast gate. Families are added root first
 * so 1D's registry validation (a variant's family must already be registered, row E5) holds.
 */
public final class WaterAbilities {
    private static final List<WaterAbility> ALL = new ArrayList<>();

    private WaterAbilities() {}

    public static synchronized void registerAll(AbilityRegistry registry) {
        CastGates.register(Element.WATER, new WaterCastGate());
        for (WaterAbility ability : build()) {
            registry.register(ability);
            ALL.add(ability);
        }
    }

    public static synchronized List<WaterAbility> all() { return List.copyOf(ALL); }

    static List<WaterAbility> build() {
        List<WaterAbility> out = new ArrayList<>();
        // One line per family is appended by Tasks 8-16, in contract order.
        out.addAll(StreamTheWater.variants());
        out.addAll(WaterBullet.variants());
        out.addAll(WaterWhip.variants());
        out.addAll(WaterShield.variants());
        out.addAll(WaterSpout.variants());
        out.addAll(WaterRings.variants());
        out.addAll(IceClaws.variants());
        out.addAll(IceBreath.variants());
        out.addAll(WaterCloak.variants());
        out.addAll(IceSpear.variants());
        out.addAll(IcePrison.variants());
        out.addAll(IceSled.variants());
        out.addAll(PhaseChange.variants());
        out.addAll(Healing.variants());
        out.addAll(Plantbending.variants());
        out.addAll(Bloodbending.variants());
        return out;
    }
}
