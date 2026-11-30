package com.avatarbending.sound;

import com.avatarbending.core.water.WaterSoundCatalog;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The generated water sounds, their {@code sounds.json} events, their subtitles and the catalog must agree
 * EXACTLY with the generator's manifest ({@code build_scripts/water_sounds_manifest.json}, the provenance
 * record and this test's oracle): every manifest file exists, every catalog ability cue is either a generated
 * file or a reference to a generated hero, sounds.json lists every cue, and no file or event is an orphan.
 * The audio is checked at the byte level (OGG Vorbis, mono, 44.1 kHz) with {@link FireSoundAssetsTest#parseOgg}.
 */
class WaterSoundAssetsTest {

    static final Path MANIFEST = Paths.get("build_scripts", "water_sounds_manifest.json");
    static final Path SOUND_DIR = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds", "water");
    static final Path SOUNDS_JSON = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds.json");
    static final Path LANG = Paths.get("src", "main", "resources", "assets", "avatarbending", "lang", "en_us.json");

    record ManifestCue(String name, String cue, boolean loop, double seconds, String file) {}

    static String manifestRaw() throws IOException {
        return Files.readString(MANIFEST, StandardCharsets.UTF_8);
    }

    static List<ManifestCue> manifest() throws IOException {
        JsonObject root = JsonParser.parseString(manifestRaw()).getAsJsonObject();
        List<ManifestCue> out = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("cues")) {
            JsonObject c = e.getAsJsonObject();
            assertTrue(c.get("success").getAsBoolean(), "manifest 'cues' holds successes only: " + c.get("name"));
            out.add(new ManifestCue(c.get("name").getAsString(), c.get("cue").getAsString(), c.get("loop").getAsBoolean(),
                    c.getAsJsonObject("probe").get("actual_seconds").getAsDouble(), c.get("file").getAsString()));
        }
        return out;
    }

    static JsonObject soundsJson() throws IOException {
        return JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** Ability cues that need a generated file of their own (the hero references play the hero's file). */
    static Set<String> generatedCues() {
        Set<String> out = new TreeSet<>(WaterSoundCatalog.all()); // ability cues + the gear lane's item cues
        out.removeAll(WaterSoundCatalog.HERO_REFERENCES.keySet());
        return out;
    }

    @Test
    void theManifestNamesEveryGeneratedAbilityCueOnceAndNoSecret() throws IOException {
        Set<String> cues = new TreeSet<>();
        Set<String> names = new TreeSet<>();
        for (ManifestCue c : manifest()) {
            assertTrue(cues.add(c.cue()), "duplicate manifest cue " + c.cue());
            assertTrue(names.add(c.name()), "duplicate manifest name " + c.name());
            assertEquals(WaterSoundCatalog.fileName(c.cue()), c.name(), c.cue() + ": file name");
            assertEquals("sounds/water/" + c.name() + ".ogg", c.file());
            assertEquals(WaterSoundCatalog.isLoop(c.cue()), c.loop(), c.cue() + ": loop flag must match the catalog");
        }
        assertEquals(generatedCues(), cues, "the manifest must hold exactly the generated water cues");
        String raw = manifestRaw();
        assertFalse(raw.contains("xi-api-key"), "the manifest must not carry request headers");
        assertFalse(Pattern.compile("sk_[A-Za-z0-9]{16,}").matcher(raw).find(), "the manifest must not carry an API key");
    }

    @Test
    void everyManifestCueHasAnOggFileAndNoFileIsAnOrphan() throws IOException {
        Set<String> expected = new TreeSet<>();
        List<String> missing = new ArrayList<>();
        for (ManifestCue c : manifest()) {
            expected.add(c.name() + ".ogg");
            if (!Files.isRegularFile(SOUND_DIR.resolve(c.name() + ".ogg"))) missing.add(c.name());
        }
        assertTrue(missing.isEmpty(), "manifest cues with no .ogg: " + missing);
        Set<String> files = new TreeSet<>();
        try (Stream<Path> s = Files.list(SOUND_DIR)) {
            s.forEach(p -> files.add(p.getFileName().toString()));
        }
        files.removeAll(expected);
        assertTrue(files.isEmpty(), "files under sounds/water that no manifest cue names: " + files);
    }

    @Test
    void soundsJsonListsEveryCueWithItsFileOrHeroAndASubtitle() throws IOException {
        JsonObject json = soundsJson();
        for (String cue : WaterSoundCatalog.all()) {
            assertTrue(json.has(cue), "sounds.json has no event " + cue);
            JsonObject event = json.getAsJsonObject(cue);
            assertEquals("subtitles.avatarbending." + cue, event.get("subtitle").getAsString(), cue + ": subtitle key");
            JsonArray sounds = event.getAsJsonArray("sounds");
            assertEquals(1, sounds.size(), cue + ": one sound (a sounds list is a random choice, never a layer)");
            JsonObject s = sounds.get(0).getAsJsonObject();
            String hero = WaterSoundCatalog.HERO_REFERENCES.get(cue);
            if (hero != null) {
                assertEquals("avatarbending:" + hero, s.get("name").getAsString(), cue + " must play its hero");
                assertEquals("event", s.get("type").getAsString(), cue + ": a hero reference is an event reference");
            } else {
                assertEquals("avatarbending:water/" + WaterSoundCatalog.fileName(cue), s.get("name").getAsString(), cue);
                assertFalse(s.has("type") && !"file".equals(s.get("type").getAsString()), cue + ": must be a file");
            }
        }
        Set<String> orphans = new TreeSet<>();
        for (String key : json.keySet()) {
            if (key.startsWith("water.") && !WaterSoundCatalog.all().contains(key)) orphans.add(key);
        }
        assertTrue(orphans.isEmpty(), "sounds.json water.* events the catalog does not register: " + orphans);
    }

    @Test
    void everySubtitleIsInEnUsAsOneContiguousBlock() throws IOException {
        List<String> lines = Files.readAllLines(LANG, StandardCharsets.UTF_8);
        JsonObject lang = JsonParser.parseString(String.join("\n", lines)).getAsJsonObject();
        for (String cue : WaterSoundCatalog.all()) {
            String key = "subtitles.avatarbending." + cue;
            assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "en_us.json has no subtitle " + key);
        }
        List<Integer> at = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).trim().startsWith("\"subtitles.avatarbending.water.")) at.add(i);
        }
        assertEquals(at.get(at.size() - 1) - at.get(0) + 1, at.size(), "water subtitles must be one contiguous block");
    }

    @Test
    void everyFileIsMono44kVorbisOfItsManifestLength() throws IOException {
        List<String> problems = new ArrayList<>();
        for (ManifestCue c : manifest()) {
            Path file = SOUND_DIR.resolve(c.name() + ".ogg");
            if (!Files.isRegularFile(file)) {
                problems.add(c.name() + ": file missing");
                continue;
            }
            FireSoundAssetsTest.OggInfo info = FireSoundAssetsTest.parseOgg(Files.readAllBytes(file));
            if (info.channels() != 1) problems.add(c.name() + ": " + info.channels() + " channels (positional sound needs mono)");
            if (info.sampleRate() != 44100) problems.add(c.name() + ": sample rate " + info.sampleRate());
            if (info.seconds() > 5.1 || info.seconds() < 0.3) problems.add(c.name() + ": duration " + info.seconds() + " s");
            if (Math.abs(info.seconds() - c.seconds()) > 0.15) {
                problems.add(c.name() + ": file is " + info.seconds() + " s but the manifest says " + c.seconds());
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void layeredAndReferencedCuesAllResolveToGeneratedAudio() throws IOException {
        Set<String> generated = new TreeSet<>();
        for (ManifestCue c : manifest()) generated.add(c.cue());
        for (Map.Entry<String, String> ref : WaterSoundCatalog.HERO_REFERENCES.entrySet()) {
            assertTrue(generated.contains(ref.getValue()), ref.getKey() + " plays " + ref.getValue() + ", which has no file");
        }
        WaterSoundCatalog.LAYERS.forEach((cue, layers) -> layers.forEach(
                l -> assertTrue(generated.contains(l), cue + " layers " + l + ", which has no file")));
    }
}
