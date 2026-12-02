package com.avatarbending.core.earth;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EarthScrollFamiliesTest {

    @Test
    void theFamilyIdsAreExactlyTheFixedInterfaceIds() {
        assertEquals(List.of("earth_fists", "rock_column", "earth_wall", "earth_gauntlet", "earthquake_stomp"),
                EarthScrollFamilies.NOVICE);
        assertEquals(List.of("slab_shackles", "mire", "earth_wave", "rock_gloves", "dust_cloud", "sand_spout"),
                EarthScrollFamilies.ADEPT);
        assertEquals(List.of("seismic_sense", "metalbending", "earth_armor", "lavabending"), EarthScrollFamilies.MASTER);
    }

    @Test
    void fifteenDistinctFamiliesIncludingLavabending() {
        Set<String> all = new HashSet<>(EarthScrollFamilies.all());
        assertEquals(15, EarthScrollFamilies.all().size());
        assertEquals(15, all.size(), "tiers must not share a family");
        assertTrue(all.contains("lavabending"), "lavabending (#14) is built: a Master family");
        assertEquals("scroll_lavabending", EarthScrollFamilies.itemPath("lavabending"));
    }

    @Test
    void idsAreNamespacedAndItemPathsArePrefixed() {
        assertEquals("avatarbending:mire", EarthScrollFamilies.abilityId("mire"));
        assertEquals("scroll_mire", EarthScrollFamilies.itemPath("mire"));
    }
}
