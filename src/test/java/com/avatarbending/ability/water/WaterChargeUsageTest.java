package com.avatarbending.ability.water;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Water's own pin of which abilities read the charge (ChargeUsageTest is scoped to fire and earth).
 * Ruling T8-4: only the L variants that scale with hold declare usesCharge; R and shift are presses.
 * Whoever adds a water ability that reads the charge adds its id here, on purpose.
 */
class WaterChargeUsageTest {

    @Test
    void exactlyTheWaterAbilitiesThatReadChargeDeclareIt() {
        Abilities.bootstrap();
        Set<String> declared = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.all()) {
            if (a.element() == Element.WATER && a.usesCharge()) declared.add(a.id());
        }
        assertEquals(Set.of(
                "avatarbending:stream_the_water", // WaterStreamRules.blocksToDraw: a held draw takes up to 3 blocks
                "avatarbending:water_bullet",     // WaterBulletRules.shotFor: hold L is the blast
                "avatarbending:water_rings",     // hold L: one, two or three rings
                "avatarbending:water_shield",    // ShieldMath: the hold is the disc's compression
                "avatarbending:water_spout",     // SpoutMath.height: the hold asks for more height (capped by water)
                "avatarbending:water_whip",      // WaterWhipRules: hold L raises reach and damage
                // Plan 2D Tasks 15-16 (lane-water-s3): every variant reads the hold.
                "avatarbending:healing", "avatarbending:healing_ally", "avatarbending:healing_cleanse",
                "avatarbending:plantbending", "avatarbending:plantbending_drain", "avatarbending:plantbending_liquids",
                "avatarbending:bloodbending", "avatarbending:bloodbending_marionette",
                // Plan 2D Tasks 10-12 (lane-water-s2): only the L holds read the charge (ruling T8-4).
                "avatarbending:ice_breath", "avatarbending:ice_spear", "avatarbending:ice_prison"),
                declared);
    }
}
