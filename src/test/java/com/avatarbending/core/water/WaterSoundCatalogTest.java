package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pure Water sound catalog: ids, families, heroes, palette, loops, layers, file names. */
class WaterSoundCatalogTest {

    @Test
    void familiesAreExactlyTheSixteenRootsOfTheArchitectureContract() {
        assertEquals(List.of("stream_the_water", "water_bullet", "water_whip", "water_shield",
                "ice_claws", "water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
                "water_spout", "water_rings", "phase_change", "healing", "plantbending",
                "bloodbending"), WaterSoundCatalog.FAMILIES);
        List<String> roots = WaterAbilityIds.FAMILIES.stream().map(WaterAbilityIds.Family::root).toList();
        assertEquals(roots, WaterSoundCatalog.FAMILIES, "sound families must follow the ability roster");
    }

    @Test
    void everyFamilyHasWindupReleaseImpactAndLoop() {
        assertEquals(List.of("windup", "release", "impact", "loop"), WaterSoundCatalog.PHASES);
        assertEquals(64, WaterSoundCatalog.familyCues().size());
        for (String root : WaterSoundCatalog.FAMILIES) {
            for (String phase : WaterSoundCatalog.PHASES) {
                assertTrue(WaterSoundCatalog.all().contains("water." + root + "." + phase),
                        "missing " + root + " " + phase);
            }
        }
    }

    @Test
    void heroCuesAreExactlyTheEightOfRulingP9() {
        assertEquals(List.of("water.release", "water.ice_freeze", "water.whip", "water.ice_breath",
                "water.spout_loop", "water.healing", "water.bloodbending", "water.full_moon"),
                WaterSoundCatalog.HERO);
    }

    @Test
    void paletteUsesTheIdsWaterSoundCuesAlreadyPlays() {
        assertEquals(List.of("water.draw", "water.hold_slosh", "water.impact", "water.stream_loop",
                "water.ice_shatter", "water.ice_groan", "water.creeping_ice", "water.sled", "water.steam",
                "water.plant", "water.plant_wither", "water.frost_spread"), WaterSoundCatalog.PALETTE);
    }

    @Test
    void catalogHasNoDuplicatesAndTheExpectedSize() {
        List<String> all = WaterSoundCatalog.all();
        assertEquals(all.size(), new HashSet<>(all).size(), "duplicate cue id");
        assertEquals(8 + 12 + 64, WaterSoundCatalog.abilityCues().size());
        assertEquals(WaterSoundCatalog.abilityCues().size() + WaterSoundCatalog.ITEM_AND_CULTURE.size(), all.size());
        for (String cue : all) {
            assertTrue(cue.matches("water\\.[a-z0-9_.]+"), "malformed id " + cue);
        }
        for (String cue : WaterSoundCatalog.ITEM_AND_CULTURE) {
            assertTrue(cue.startsWith("water.item.") || cue.startsWith("water.ice_dodging."),
                    "item/culture ids live under water.item. or water.ice_dodging.: " + cue);
        }
    }

    @Test
    void layersOnlyReferenceCatalogCues() {
        WaterSoundCatalog.LAYERS.forEach((cue, layers) -> {
            assertTrue(WaterSoundCatalog.all().contains(cue), "layered cue not in catalog: " + cue);
            layers.forEach(l -> assertTrue(WaterSoundCatalog.all().contains(l), "unknown layer " + l));
            assertFalse(layers.contains(cue), cue + " layered on itself");
        });
        assertEquals(List.of(WaterSoundCatalog.ICE_GROAN), WaterSoundCatalog.layersOf("water.ice_prison.release"));
        assertEquals(List.of(), WaterSoundCatalog.layersOf("water.water_whip.release"));
    }

    @Test
    void heroReferencesPointFamilyBeatsAtHeroes() {
        WaterSoundCatalog.HERO_REFERENCES.forEach((cue, hero) -> {
            assertTrue(WaterSoundCatalog.familyCues().contains(cue), cue);
            assertTrue(WaterSoundCatalog.HERO.contains(hero), hero);
        });
        assertEquals(WaterSoundCatalog.WHIP, WaterSoundCatalog.HERO_REFERENCES.get("water.water_whip.release"));
    }

    @Test
    void loopsAreEveryFamilyLoopAndTheLoopingPaletteAndHeroes() {
        for (String root : WaterSoundCatalog.FAMILIES) {
            assertTrue(WaterSoundCatalog.isLoop(WaterSoundCatalog.familyCue(root, "loop")), root);
            assertFalse(WaterSoundCatalog.isLoop(WaterSoundCatalog.familyCue(root, "release")), root);
        }
        for (String loop : List.of("water.spout_loop", "water.bloodbending", "water.hold_slosh",
                "water.stream_loop", "water.sled")) {
            assertTrue(WaterSoundCatalog.isLoop(loop), loop);
        }
        assertFalse(WaterSoundCatalog.isLoop(WaterSoundCatalog.ICE_FREEZE));
    }

    @Test
    void familyCueRejectsUnknownRootsAndPhases() {
        assertEquals("water.water_whip.release", WaterSoundCatalog.familyCue("water_whip", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.familyCue("fire_whip", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.familyCue("water_whip", "charge"));
    }

    @Test
    void fileNamesAreFlatUniqueAndStripTheElementPrefix() {
        assertEquals("spout_loop", WaterSoundCatalog.heroFileName("water.spout_loop"));
        assertEquals("ice_spear_impact", WaterSoundCatalog.fileName("water.ice_spear.impact"));
        assertEquals("creeping_ice", WaterSoundCatalog.fileName("water.creeping_ice"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.heroFileName("water.draw"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.fileName("water.water_whip.release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.fileName("fire.whip"));
        Set<String> files = new HashSet<>();
        for (String cue : WaterSoundCatalog.abilityCues()) {
            if (WaterSoundCatalog.HERO_REFERENCES.containsKey(cue)) continue;
            assertTrue(files.add(WaterSoundCatalog.fileName(cue)), "two cues share the file of " + cue);
        }
        assertEquals(84 - WaterSoundCatalog.HERO_REFERENCES.size(), files.size());
    }
}
