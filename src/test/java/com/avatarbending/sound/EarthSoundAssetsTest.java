package com.avatarbending.sound;

import com.avatarbending.core.earth.EarthSoundNames;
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
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The generated earth sounds (build_scripts/earth/generate_earth_sounds.py) agree with their manifest,
 * which is this test's oracle: every successful cue has a mono 44.1 kHz OGG Vorbis file and a
 * {@code sounds.json} event; every ability cue name ({@link EarthSoundNames} families x cues + extras)
 * resolves to a file that exists; no earth OGG is an orphan. World cues (Plan 3C) and the equipment
 * lane's {@code MOMENTS} (Plan 3D) are required too; the jing-gate hero cue is not yet.
 */
class EarthSoundAssetsTest {

    static final Path MANIFEST = Paths.get("build_scripts", "earth", "earth_sounds_manifest.json");
    static final Path SOUND_DIR = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds", "earth");
    static final Path SOUNDS_JSON = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds.json");

    record Cue(String name, String file, boolean success) {}

    static List<Cue> manifest() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8)).getAsJsonObject();
        List<Cue> out = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("cues")) {
            JsonObject c = e.getAsJsonObject();
            out.add(new Cue(c.get("name").getAsString(), c.get("file").getAsString(), c.get("success").getAsBoolean()));
        }
        return out;
    }

    static JsonObject soundsJson() throws IOException {
        return JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** "avatarbending:earth/x" -> src/main/resources/assets/avatarbending/sounds/earth/x.ogg */
    static Path fileOf(String soundName) {
        String path = soundName.substring(soundName.indexOf(':') + 1);
        return Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds", path + ".ogg");
    }

    static List<String> requiredEvents() {
        List<String> out = new ArrayList<>();
        for (String f : EarthSoundNames.FAMILIES) for (String c : EarthSoundNames.CUES) out.add(EarthSoundNames.family(f, c));
        out.addAll(EarthSoundNames.EXTRA);
        out.addAll(EarthSoundNames.WORLD);
        out.addAll(EarthSoundNames.MOMENTS);   // the equipment lane's item, lesson and badgermole cues (G-4)
        out.add(EarthSoundNames.hero("neutral_jing_gate"));   // the one hero cue with its own generated clip
        return out;
    }

    @Test
    void theManifestCoversEveryAbilityCueAndHoldsNoSecret() throws IOException {
        Set<String> names = new TreeSet<>();
        for (Cue c : manifest()) names.add(c.name());
        assertEquals(new TreeSet<>(requiredEvents()), names, "one generated cue per ability event name");
        String raw = Files.readString(MANIFEST, StandardCharsets.UTF_8);
        assertFalse(raw.contains("xi-api-key"), "the manifest must not carry request headers");
        assertFalse(Pattern.compile("sk_[A-Za-z0-9]{16,}").matcher(raw).find(), "the manifest must not carry an API key");
    }

    @Test
    void everyAbilityEventResolvesToAnExistingMonoOgg() throws IOException {
        JsonObject json = soundsJson();
        List<String> problems = new ArrayList<>();
        for (String event : requiredEvents()) {
            if (!json.has(event)) { problems.add(event + ": no sounds.json entry"); continue; }
            for (JsonElement s : json.getAsJsonObject(event).getAsJsonArray("sounds")) {
                String name = s.isJsonObject() ? s.getAsJsonObject().get("name").getAsString() : s.getAsString();
                Path file = fileOf(name);
                if (!Files.exists(file)) { problems.add(event + ": missing " + file); continue; }
                FireSoundAssetsTest.OggInfo info = FireSoundAssetsTest.parseOgg(Files.readAllBytes(file));
                if (info.channels() != 1) problems.add(event + ": " + info.channels() + " channels");
                if (info.sampleRate() != 44100) problems.add(event + ": sample rate " + info.sampleRate());
                if (info.seconds() < 0.2 || info.seconds() > 6.0) problems.add(event + ": length " + info.seconds());
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void everyEarthSoundsJsonEntryPointsAtAFileAndNoOggIsAnOrphan() throws IOException {
        JsonObject json = soundsJson();
        Set<Path> referenced = new TreeSet<>();
        List<String> problems = new ArrayList<>();
        for (String key : json.keySet()) {
            if (!key.startsWith("earth.")) continue;
            if (!EarthSoundNames.all().contains(key)) problems.add(key + ": not an EarthSoundNames event");
            for (JsonElement s : json.getAsJsonObject(key).getAsJsonArray("sounds")) {
                Path file = fileOf(s.getAsJsonObject().get("name").getAsString());
                referenced.add(file.normalize());
                if (!Files.exists(file)) problems.add(key + ": missing " + file);
            }
        }
        try (Stream<Path> files = Files.list(SOUND_DIR)) {
            files.filter(p -> p.toString().endsWith(".ogg"))
                    .filter(p -> !referenced.contains(p.normalize()))
                    .forEach(p -> problems.add("orphan file " + p));
        }
        for (Cue c : manifest()) {
            if (c.success() && !Files.exists(Paths.get("src", "main", "resources", "assets", "avatarbending", c.file()))) {
                problems.add(c.name() + ": manifest success but no file " + c.file());
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }
}
