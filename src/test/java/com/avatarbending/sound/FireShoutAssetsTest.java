package com.avatarbending.sound;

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
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The fire kiai shouts (lane-fire, Fish Audio TTS): the manifest {@code build_scripts/fire_shouts_manifest.json}
 * is the oracle. Its successful shouts, the files under {@code sounds/fire_shouts/}, the {@code fire_shout.*}
 * events in {@code sounds.json}, {@code FireSounds.SHOUT_NAMES} and the shouts {@link FireShouts} plays must
 * all name the same set, in both directions; every file is mono 44.1 kHz Vorbis and short (a kiai, not a
 * sentence); one line per signature move.
 */
class FireShoutAssetsTest {

    static final Path MANIFEST = Paths.get("build_scripts", "fire_shouts_manifest.json");
    static final Path DIR = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds", "fire_shouts");

    static Set<String> manifestNames() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8)).getAsJsonObject();
        Set<String> out = new TreeSet<>();
        for (JsonElement e : root.getAsJsonArray("shouts")) {
            JsonObject s = e.getAsJsonObject();
            if (s.get("success").getAsBoolean()) assertTrue(out.add(s.get("name").getAsString()), "duplicate shout");
        }
        return out;
    }

    @Test
    void oneShoutPerSignatureMoveAndNoSecret() throws IOException {
        assertEquals(Set.of("lightning_low", "blazing_ring_low", "jet_propulsion_low", "fire_breathing_low"),
                manifestNames());
        String raw = Files.readString(MANIFEST, StandardCharsets.UTF_8);
        assertFalse(raw.toLowerCase().contains("bearer"), "the manifest must not carry request headers");
    }

    @Test
    void filesEventsRegistrationsAndPlayerAllMatchTheManifest() throws IOException {
        Set<String> names = manifestNames();
        Set<String> files = new TreeSet<>();
        try (Stream<Path> s = Files.list(DIR)) {
            s.forEach(p -> files.add(p.getFileName().toString().replaceFirst("\\.ogg$", "")));
        }
        assertEquals(names, files, "files under " + DIR);

        JsonObject json = JsonParser.parseString(Files.readString(FireSoundAssetsTest.SOUNDS_JSON, StandardCharsets.UTF_8))
                .getAsJsonObject();
        Set<String> events = new TreeSet<>();
        for (String key : json.keySet()) {
            if (!key.startsWith("fire_shout.")) continue;
            String n = key.substring("fire_shout.".length());
            events.add(n);
            var sounds = json.getAsJsonObject(key).getAsJsonArray("sounds");
            assertEquals(1, sounds.size(), key + ": one sound");
            assertEquals("avatarbending:fire_shouts/" + n, sounds.get(0).getAsJsonObject().get("name").getAsString());
        }
        assertEquals(names, events, "sounds.json fire_shout.* events");

        String src = Files.readString(FireSoundAssetsTest.FIRE_SOUNDS_SRC, StandardCharsets.UTF_8);
        Matcher block = Pattern.compile("SHOUT_NAMES\\s*=\\s*\\{([^}]*)\\}", Pattern.DOTALL).matcher(src);
        assertTrue(block.find(), "FireSounds must declare SHOUT_NAMES = { ... }");
        Set<String> registered = new TreeSet<>();
        Matcher lit = Pattern.compile("\"([a-z0-9_]+)\"").matcher(block.group(1));
        while (lit.find()) registered.add(lit.group(1));
        assertEquals(names, registered, "FireSounds.SHOUT_NAMES");

        Set<String> played = new TreeSet<>();
        FireShouts.SHOUTS.values().forEach(v -> played.add(v.substring("fire_shout.".length())));
        assertEquals(names, played, "every shout is played by exactly one signature move");
    }

    @Test
    void everyShoutIsAShortMono44kVorbisFile() throws IOException {
        List<String> problems = new ArrayList<>();
        for (String n : manifestNames()) {
            FireSoundAssetsTest.OggInfo info = FireSoundAssetsTest.parseOgg(Files.readAllBytes(DIR.resolve(n + ".ogg")));
            if (info.channels() != 1) problems.add(n + ": channels " + info.channels());
            if (info.sampleRate() != 44100) problems.add(n + ": rate " + info.sampleRate());
            if (info.seconds() < 0.15 || info.seconds() > 1.5) problems.add(n + ": " + info.seconds() + " s is not a kiai");
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }
}
