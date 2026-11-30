package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WaterAbilityIdsTest {
    @Test
    void sixteenFamiliesFortySevenUniqueNames() {
        assertEquals(16, WaterAbilityIds.FAMILIES.size());
        List<String> all = WaterAbilityIds.allNames();
        assertEquals(47, all.size());
        assertEquals(47, new HashSet<>(all).size(), "every name must be unique");
    }

    @Test
    void tiersMatchTheContract() {
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            MasteryTier expected = f.number() <= 5 ? MasteryTier.NOVICE
                    : f.number() <= 12 ? MasteryTier.ADEPT : MasteryTier.MASTER;
            assertEquals(expected, f.tier(), f.root());
        }
    }

    @Test
    void bloodbendingHasNoShiftVariantAndEveryOtherFamilyHasThree() {
        for (WaterAbilityIds.Family f : WaterAbilityIds.FAMILIES) {
            int expected = f.root().equals("bloodbending") ? 2 : 3;
            assertEquals(expected, f.names().size(), f.root());
        }
    }

    @Test
    void familyOfFindsTheRootForEveryVariant() {
        assertEquals("water_whip", WaterAbilityIds.familyOf("water_whip_kick").root());
        assertEquals("phase_change", WaterAbilityIds.familyOf("phase_change_counter").root());
        assertEquals("bloodbending", WaterAbilityIds.familyOf("bloodbending").root());
        assertThrows(IllegalArgumentException.class, () -> WaterAbilityIds.familyOf("fire_fists"));
    }

    @Test
    void idAndNameRoundTrip() {
        assertEquals("avatarbending:ice_sled_ramp", WaterAbilityIds.id("ice_sled_ramp"));
        assertEquals("ice_sled_ramp", WaterAbilityIds.name("avatarbending:ice_sled_ramp"));
        assertEquals("ice_sled_ramp", WaterAbilityIds.name("ice_sled_ramp"));
    }

    @Test
    void offensiveSetExcludesDefenceMobilityAndHealing() {
        assertTrue(WaterAbilityIds.isOffensive("water_bullet"));
        assertTrue(WaterAbilityIds.isOffensive("avatarbending:water_rings_razor"));
        assertFalse(WaterAbilityIds.isOffensive("water_shield"));
        assertFalse(WaterAbilityIds.isOffensive("water_rings"));
        assertFalse(WaterAbilityIds.isOffensive("ice_sled"));
        assertFalse(WaterAbilityIds.isOffensive("healing_ally"));
    }
}
