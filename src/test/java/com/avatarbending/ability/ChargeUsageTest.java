package com.avatarbending.ability;

import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Which registered abilities declare {@link Ability#usesCharge()} (review fix: chi was billed
 * {@code chiCost * (1 + charge)} even for abilities that ignore charge). The set is pinned so a
 * NEW chargeable ability (Lightning, Flame Charge, ...) cannot silently lose its charge by
 * forgetting the override: whoever adds one must also add its id here, on purpose.
 */
class ChargeUsageTest {

    @Test
    void exactlyTheAbilitiesThatReadChargeDeclareIt() {
        Abilities.bootstrap();
        Set<String> declared = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.all()) {
            // Scoped to FIRE and EARTH (4B drift E2): air pins its own set in
            // ability/air/AirChargeUsageTest; water declares usesCharge for every ability (R-INT-4).
            if ((a.element() == Element.FIRE || a.element() == Element.EARTH) && a.usesCharge()) declared.add(a.id());
        }
        assertEquals(Set.of(
                "avatarbending:earth_fists",   // EarthRules.held: hold = earth compression (chunks, damage)
                "avatarbending:earth_wall",    // EarthRules.wallWidth/wallHeight: hold = taller and wider
                "avatarbending:fire_breathing", // FireBreathCurve: the cone's width ("hold: wider")
                "avatarbending:fire_fists",    // FireFistsCurve: speed, size, damage, ignite
                "avatarbending:fire_stream",   // FireStreamCurve: reach, width, damage, targets
                "avatarbending:fire_whip",
                "avatarbending:ice_breath",    // CondensationRules: hold L is the freezing mist
                "avatarbending:ice_prison",    // IcePrison: hold L is the ice dome
                "avatarbending:ice_spear",     // IceSpearRules.spikeHeight: hold L is the iceberg spike
                "avatarbending:flame_shield",           // FlameShieldMath.deflectLifeTicks
                "avatarbending:jet_propulsion",    // JetPropulsionMath.flightTicks    // FireWhipCurve: reach
                "avatarbending:lightning",
                "avatarbending:stream_the_water", // WaterStreamRules.blocksToDraw: a held draw takes up to 3 blocks
                "avatarbending:water_bullet"),    // WaterBulletRules.shotFor: hold L is the blast        // LightningCurve: range, width, damage, ignite (the redirect stance ignores charge)
                declared);
    }
}
