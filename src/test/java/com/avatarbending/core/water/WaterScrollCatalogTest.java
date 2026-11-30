package com.avatarbending.core.water;

import com.avatarbending.core.MasteryTier;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WaterScrollCatalogTest {

    @Test
    void theNoviceScrollsAreExactlyTheFiveNoviceFamilies() {
        assertEquals(List.of("stream_the_water", "water_bullet", "water_whip", "water_shield", "ice_claws"),
                WaterScrollCatalog.ofTier(MasteryTier.NOVICE));
    }

    @Test
    void theAdeptScrollsAreTheSevenAdeptFamilies() {
        assertEquals(List.of("water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
                "water_spout", "water_rings"), WaterScrollCatalog.ofTier(MasteryTier.ADEPT));
    }

    @Test
    void bloodbendingIsTheOnlyMasterScrollAndTrialMastersHaveNone() {
        assertEquals(List.of("bloodbending"), WaterScrollCatalog.ofTier(MasteryTier.MASTER));
        for (String root : List.of("healing", "phase_change", "plantbending")) {
            assertTrue(WaterScrollCatalog.trialTaught(root));
            assertFalse(WaterScrollCatalog.all().containsKey(root), root);
        }
        assertThrows(IllegalArgumentException.class, () -> WaterScrollCatalog.tierOf("healing"));
    }

    @Test
    void theTwelveNoviceAndAdeptRootsAreTheContractsAndTiersComeFromIt() {
        int scrolled = 0;
        for (WaterAbilityIds.Family family : WaterAbilityIds.FAMILIES) {
            if (family.tier() == MasteryTier.MASTER) continue;
            assertEquals(family.tier(), WaterScrollCatalog.tierOf(family.root()), family.root());
            assertEquals("scroll_" + family.root(), WaterScrollCatalog.itemName(family.root()));
            scrolled++;
        }
        assertEquals(12, scrolled);
        assertEquals(13, WaterScrollCatalog.all().size());
    }

    @Test
    void bloodbendingIsMasterAndTaughtOnlyByHamasScroll() {
        assertEquals(MasteryTier.MASTER, WaterScrollCatalog.tierOf(WaterScrollCatalog.BLOODBENDING));
        assertEquals("hama_scroll", WaterScrollCatalog.itemName(WaterScrollCatalog.BLOODBENDING));
        assertFalse(WaterScrollCatalog.all().keySet().stream()
                .anyMatch(root -> !root.equals("bloodbending") && WaterScrollCatalog.itemName(root).equals("hama_scroll")));
    }

    @Test
    void idsAreNamespaced() {
        assertEquals("avatarbending:ice_spear", WaterScrollCatalog.abilityId("ice_spear"));
    }
}
