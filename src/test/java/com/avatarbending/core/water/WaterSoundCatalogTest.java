package com.avatarbending.core.water;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaterSoundCatalogTest {
    // Gradle runs unit tests with the project directory as the working directory.
    private static final Path SOUNDS = Path.of("src/main/resources/assets/avatarbending/sounds.json");
    private static final Path LANG = Path.of("src/main/resources/assets/avatarbending/lang/en_us.json");

    @Test
    void familiesAreExactlyTheSixteenRootsOfTheArchitectureContract() {
        assertEquals(List.of("stream_the_water", "water_bullet", "water_whip", "water_shield",
                "ice_claws", "water_cloak", "ice_spear", "ice_prison", "ice_sled", "ice_breath",
                "water_spout", "water_rings", "phase_change", "healing", "plantbending",
                "bloodbending"), WaterSoundCatalog.FAMILIES);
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
    void catalogHasNoDuplicatesAndTheExpectedSize() {
        List<String> all = WaterSoundCatalog.all();
        assertEquals(all.size(), new HashSet<>(all).size(), "duplicate cue id");
        assertEquals(8 + 12 + 64 + 21, all.size());
    }

    @Test
    void layersOnlyReferenceCatalogCues() {
        WaterSoundCatalog.LAYERS.forEach((cue, layers) -> {
            assertTrue(WaterSoundCatalog.all().contains(cue), "layered cue not in catalog: " + cue);
            layers.forEach(l -> assertTrue(WaterSoundCatalog.all().contains(l), "unknown layer " + l));
        });
        assertEquals(List.of(), WaterSoundCatalog.layersOf("water.item.skiff_paddle"));
    }

    @Test
    void familyCueRejectsUnknownRootsAndPhases() {
        assertEquals("water.water_whip.release", WaterSoundCatalog.familyCue("water_whip", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.familyCue("fire_whip", "release"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.familyCue("water_whip", "charge"));
    }

    @Test
    void heroFileNamesStripTheElementPrefix() {
        assertEquals("spout_loop", WaterSoundCatalog.heroFileName("water.spout_loop"));
        assertThrows(IllegalArgumentException.class, () -> WaterSoundCatalog.heroFileName("water.draw"));
    }

    @Test
    void soundsJsonDeclaresEveryCueWithItsSubtitle() throws IOException {
        String json = Files.readString(SOUNDS, StandardCharsets.UTF_8);
        for (String cue : WaterSoundCatalog.all()) {
            assertTrue(json.contains("\"" + cue + "\": {"), "sounds.json has no entry for " + cue);
            assertTrue(json.contains("\"subtitle\": \"subtitles.avatarbending." + cue + "\""),
                    "sounds.json entry " + cue + " has no subtitle");
        }
    }

    @Test
    void langDeclaresEverySubtitle() throws IOException {
        String lang = Files.readString(LANG, StandardCharsets.UTF_8);
        for (String cue : WaterSoundCatalog.all()) {
            assertTrue(lang.contains("\"subtitles.avatarbending." + cue + "\":"),
                    "en_us.json has no subtitle for " + cue);
        }
    }
}
