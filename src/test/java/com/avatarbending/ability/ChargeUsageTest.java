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
                "avatarbending:earth_gauntlet", // hold = both gauntlets (damage, knockback, resistance)
                "avatarbending:earth_wall",    // EarthRules.wallWidth/wallHeight: hold = taller and wider
                "avatarbending:rock_column",   // EarthRules.held: hold = rut stream (steps, damage)
                "avatarbending:earth_wave",    // EarthWaveRules.rideTicks/topSpeed/crestScale: hold = longer, faster, higher ride
                "avatarbending:slab_shackles", // hold = earth sinking (pit, collar height, hold length)
                "avatarbending:earthquake_stomp", // EarthRules.held / fissureLength: hold = a fissure instead of the stomp
                "avatarbending:blazing_ring",  // BlazingRingCampMath: a full hold raises the camp ring, radius by charge
                "avatarbending:fire_breathing", // FireBreathCurve: the cone's width ("hold: wider")
                "avatarbending:fire_fists",    // FireFistsCurve: speed, size, damage, ignite
                "avatarbending:fire_stream",   // FireStreamCurve: reach, width, damage, targets
                "avatarbending:fire_whip",
                "avatarbending:flame_shield",           // FlameShieldMath.deflectLifeTicks
                "avatarbending:jet_propulsion",    // JetPropulsionMath.flightTicks    // FireWhipCurve: reach
                "avatarbending:combustion",        // CombustionRules: hold under 12 ticks only fizzles
                "avatarbending:combustion_spark",  // CombustionRules.SPARK_MIN_CHARGE_TICKS: the short windup
                "avatarbending:lightning",         // LightningCurve: range, width, damage, ignite (the redirect stance ignores charge)
                "avatarbending:mire",              // EarthRules.held: hold = a wider 5x5 quicksand patch
                "avatarbending:sand_spout",       // EarthRules.held: hold = the ridden spout; charge = its height and life
                "avatarbending:metalbending",      // EarthRules.held: hold = the ironshard cloud
                "avatarbending:lavabending"),      // EarthRules.held: hold = the lava column, height by charge
                declared);
    }
}
