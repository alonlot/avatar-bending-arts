package com.avatarbending.ability.water;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import com.avatarbending.core.water.WaterAbilityIds;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Which WATER abilities declare {@link Ability#usesCharge()} (the water half of 1D's ChargeUsageTest,
 * which dev scoped to fire and earth). Only an L variant whose "hold L" does something reads the
 * charge (ruling T8-4); R and shift are presses. A new water hold must be added here on purpose.
 * Scoped to the families of Plan 2D Tasks 8 and 10-12; the master families (Tasks 15-16) still use the
 * base default (every variant declares) and are pinned by their own lane.
 */
class WaterChargeUsageTest {
    private static final Set<String> SCOPE = Set.of("stream_the_water", "water_bullet", "ice_claws", "ice_breath",
            "water_cloak", "ice_spear", "ice_prison", "ice_sled");

    @Test
    void exactlyTheWaterHoldsDeclareCharge() {
        Abilities.bootstrap();
        Set<String> declared = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.all()) {
            if (a.element() == Element.WATER && a.usesCharge() && SCOPE.contains(WaterAbilityIds.familyOf(a.id()).root())) {
                declared.add(a.id());
            }
        }
        assertEquals(new TreeSet<>(Set.of(
                "avatarbending:stream_the_water", // WaterStreamRules.blocksToDraw: a held draw takes up to 3 blocks
                "avatarbending:water_bullet",     // WaterBulletRules.shotFor: hold L is the blast
                "avatarbending:ice_breath",       // hold L: the freezing mist
                "avatarbending:ice_spear",        // IceSpearRules.spikeHeight: hold L is the iceberg spike
                "avatarbending:ice_prison")),     // hold L: the ice dome
                declared);
    }
}
