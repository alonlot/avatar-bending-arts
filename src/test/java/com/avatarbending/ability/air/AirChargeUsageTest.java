package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.core.Element;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The air half of the charge pin (drift E2; ChargeUsageTest is scoped to FIRE): every registered
 * air ability declares {@code usesCharge()} exactly when its AirTuning row is {@code charged}.
 */
class AirChargeUsageTest {
    @Test
    void everyRegisteredAirAbilityDeclaresChargeExactlyAsItsRow() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.all()) {
            if (a.element() != Element.AIR) continue;
            assertEquals(AirTuning.of(a.id()).charged(), a.usesCharge(), a.id());
        }
    }
}
