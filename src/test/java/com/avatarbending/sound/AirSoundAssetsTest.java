package com.avatarbending.sound;

import com.avatarbending.ability.air.AirTuning;
import com.avatarbending.core.sound.AirCueTable;
import com.avatarbending.core.sound.SoundCue;
import com.avatarbending.core.sound.SoundLayer;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Air sound wiring (ruling R-SOUND-4B, drift S3): the cue table, the generator's catalog and
 * manifest (the oracle), the OGG files, the {@code sounds.json} air block and the registry agree.
 * Every cue either has its OGG + a {@code sounds.json} entry, or is on the explicit
 * {@link AirCueTable#FALLBACK_ONLY} list (and then has neither), so no air beat is silent.
 */
class AirSoundAssetsTest {
    static final Path GENERATOR = Paths.get("build_scripts", "air", "generate_air_sounds.py");
    static final Path MANIFEST = Paths.get("build_scripts", "air", "air_sounds_manifest.json");
    static final Path SOUND_DIR = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds", "air");
    static final Path SOUNDS_JSON = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds.json");
    static final Path REGISTRY_SRC = Paths.get("src", "main", "java", "com", "avatarbending", "registry", "AirSounds.java");

    record ManifestCue(String name, boolean loop, List<String> abilities, boolean success) {}

    static Map<String, ManifestCue> manifest() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8)).getAsJsonObject();
        Map<String, ManifestCue> out = new HashMap<>();
        for (JsonElement e : root.getAsJsonArray("cues")) {
            JsonObject c = e.getAsJsonObject();
            List<String> abilities = new ArrayList<>();
            for (JsonElement a : c.getAsJsonArray("abilities")) abilities.add(a.getAsString());
            out.put(c.get("name").getAsString(), new ManifestCue(c.get("name").getAsString(),
                    c.get("loop").getAsBoolean(), abilities, c.has("success") && c.get("success").getAsBoolean()));
        }
        return out;
    }

    /** Cue names declared in the generator's ABILITY_CUES and WORLD_CUES dictionaries. */
    static Set<String> catalogNames() throws IOException {
        String src = Files.readString(GENERATOR, StandardCharsets.UTF_8);
        Set<String> names = new TreeSet<>();
        Matcher m = Pattern.compile("(?m)^\\s+\"([a-z0-9_]+)\":\\s*cue\\(").matcher(src);
        while (m.find()) names.add(m.group(1));
        return names;
    }

    static JsonObject soundsJson() throws IOException {
        return JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void theTableIsExactlyTheGeneratorCatalog() throws IOException {
        assertEquals(catalogNames(), new TreeSet<>(AirCueTable.names()),
                "add a cue in generate_air_sounds.py AND as one AirCueTable row");
        assertFalse(AirCueTable.names().isEmpty());
    }

    @Test
    void everyRowMatchesItsManifestRecord() throws IOException {
        Map<String, ManifestCue> manifest = manifest();
        for (AirCueTable.Row row : AirCueTable.ROWS) {
            ManifestCue m = manifest.get(row.name());
            if (m == null) {
                assertTrue(AirCueTable.FALLBACK_ONLY.contains(row.name()), row.name() + " not generated and not on the fallback list");
                continue;
            }
            assertEquals(new TreeSet<>(m.abilities()), new TreeSet<>(row.abilities()), row.name() + " abilities");
            assertEquals(m.loop(), row.loop(), row.name() + " loop flag");
        }
    }

    @Test
    void everyCueHasItsFileAndSoundsJsonEntryOrIsAnExplicitFallback() throws IOException {
        JsonObject sounds = soundsJson();
        Map<String, ManifestCue> manifest = manifest();
        for (AirCueTable.Row row : AirCueTable.ROWS) {
            String key = AirCueTable.EVENT_PREFIX + row.name();
            Path ogg = SOUND_DIR.resolve(row.name() + ".ogg");
            if (AirCueTable.FALLBACK_ONLY.contains(row.name())) {
                assertFalse(Files.exists(ogg), row.name() + " has its OGG now: take it off FALLBACK_ONLY");
                assertFalse(sounds.has(key), row.name() + " is fallback-only but has a sounds.json entry");
                continue;
            }
            assertTrue(Files.isRegularFile(ogg), "missing " + ogg);
            try (InputStream in = Files.newInputStream(ogg)) {
                assertArrayEquals("OggS".getBytes(StandardCharsets.US_ASCII), in.readNBytes(4), ogg + " is not OGG");
            }
            assertTrue(manifest.containsKey(row.name()) && manifest.get(row.name()).success(),
                    row.name() + " has a file but no successful manifest record");
            assertTrue(sounds.has(key), "sounds.json lacks " + key);
            JsonArray list = sounds.getAsJsonObject(key).getAsJsonArray("sounds");
            assertEquals(1, list.size(), key);
            JsonObject s = list.get(0).getAsJsonObject();
            assertEquals("avatarbending:air/" + row.name(), s.get("name").getAsString(), key);
            boolean stream = s.has("stream") && s.get("stream").getAsBoolean();
            assertEquals(row.loop(), stream, key + ": loop cues stream, one-shots do not");
        }
    }

    @Test
    void theSoundsJsonAirBlockIsContiguousAndNamesNoUnknownCue() throws IOException {
        Set<String> expected = new HashSet<>();
        for (String n : AirCueTable.names()) if (!AirCueTable.FALLBACK_ONLY.contains(n)) expected.add("air." + n);
        List<String> keys = new ArrayList<>(soundsJson().keySet());
        List<Integer> at = new ArrayList<>();
        Set<String> air = new HashSet<>();
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i).startsWith("air.")) {
                air.add(keys.get(i));
                at.add(i);
            }
        }
        assertEquals(expected, air);
        if (!at.isEmpty()) assertEquals(at.size() - 1, at.get(at.size() - 1) - at.get(0), "one contiguous air block");
    }

    @Test
    void theRegistryIsDrivenByTheTable() throws IOException {
        String src = Files.readString(REGISTRY_SRC, StandardCharsets.UTF_8);
        assertTrue(src.contains("AirCueTable.names()"), "AirSounds must register every table row");
        assertTrue(src.contains("AirCueTable.EVENT_PREFIX"));
    }

    @Test
    void rowsNameRealAbilitiesAndEveryBeatLookupIsUnambiguous() {
        Set<String> paths = new HashSet<>();
        for (AirTuning.Entry e : AirTuning.ROSTER) paths.add(e.path());
        for (AirCueTable.Row row : AirCueTable.ROWS) {
            for (String a : row.abilities()) assertTrue(paths.contains(a) || a.equals("glider") || row.name().startsWith("world_"), row.name() + ": " + a);
        }
        for (AirTuning.Entry e : AirTuning.ROSTER) {
            for (AirCueTable.Beat beat : AirCueTable.Beat.values()) {
                List<String> preferred = AirCueTable.preferredFor(e.path(), beat);
                assertTrue(preferred.size() <= 1, e.id() + " " + beat + " is ambiguous: " + preferred);
            }
        }
        for (AirTuning.Entry root : AirTuning.roots()) {
            boolean any = false;
            for (AirCueTable.Row row : AirCueTable.ROWS) any |= row.abilities().contains(root.path());
            assertTrue(any, root.id() + " has no generated cue at all");
        }
    }

    @Test
    void lookupPrefersTheAbilitysOwnCueThenItsFamily() {
        assertEquals("air_blast_kick_release", AirCueTable.beatCue("avatarbending:air_blast_kick", "avatarbending:air_blast",
                AirCueTable.Beat.RELEASE).orElseThrow());
        assertEquals("air_blast_release", AirCueTable.beatCue("air_blast", "air_blast", AirCueTable.Beat.RELEASE).orElseThrow());
        assertEquals("air_ball_form", AirCueTable.beatCue("air_ball", "air_ball", AirCueTable.Beat.WINDUP).orElseThrow());
        assertEquals("air_bomb_impact", AirCueTable.beatCue("air_bomb_explosion", "air_bomb", AirCueTable.Beat.IMPACT).orElseThrow(),
                "no own impact: the family's");
        assertTrue(AirCueTable.beatCue("tornado_ride", "tornado", AirCueTable.Beat.RELEASE).isEmpty());
        SoundCue kick = AirCueTable.cue("air_blast_kick_release").orElseThrow();
        assertEquals("avatarbending:air.air_blast_kick_release", kick.layers().get(0).soundId());
    }

    @Test
    void everyFallbackIsAPlayableVanillaLayer() {
        for (AirCueTable.Beat beat : AirCueTable.Beat.values()) {
            SoundCue cue = AirCueTable.fallback(beat);
            assertFalse(cue.layers().isEmpty(), beat + " would be silent");
            for (SoundLayer l : cue.layers()) {
                assertEquals(List.of(), l.problems(), beat + " " + l);
                assertTrue(l.soundId().startsWith("minecraft:"), l.soundId());
            }
        }
    }
}
