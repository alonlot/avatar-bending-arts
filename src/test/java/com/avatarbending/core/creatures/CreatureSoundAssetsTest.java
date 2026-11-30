package com.avatarbending.core.creatures;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * The creature sound catalog, the generator's manifest (the oracle,
 * {@code build_scripts/creatures/creature_sounds_manifest.json}), {@code sounds.json} and the OGG
 * files under {@code sounds/creatures/} agree exactly, both ways; every file is OGG Vorbis, mono,
 * 44.1 kHz (checked from the bytes of the Vorbis identification header).
 */
class CreatureSoundAssetsTest {
    static final Path MANIFEST = Paths.get("build_scripts", "creatures", "creature_sounds_manifest.json");
    static final Path SOUND_ROOT = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds");
    static final Path SOUNDS_JSON = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds.json");

    static Set<String> manifestCues() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8)).getAsJsonObject();
        Set<String> out = new LinkedHashSet<>();
        for (JsonElement e : root.getAsJsonArray("cues")) {
            JsonObject c = e.getAsJsonObject();
            assertTrue(c.get("success").getAsBoolean(), "manifest cue failed: " + c.get("name"));
            out.add(c.get("name").getAsString());
        }
        return out;
    }

    @Test
    void catalogEqualsManifest() throws IOException {
        assertEquals(new TreeSet<>(CreatureSoundCatalog.all()), new TreeSet<>(manifestCues()));
    }

    @Test
    void everyCueHasASoundsJsonEventPointingAtItsFile() throws IOException {
        JsonObject sounds = JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8)).getAsJsonObject();
        for (String cue : CreatureSoundCatalog.all()) {
            assertTrue(sounds.has(cue), "sounds.json misses " + cue);
            JsonObject event = sounds.getAsJsonObject(cue);
            String name = event.getAsJsonArray("sounds").get(0).getAsJsonObject().get("name").getAsString();
            assertEquals("avatarbending:" + CreatureSoundCatalog.soundPath(cue), name);
            assertEquals("subtitles.avatarbending." + cue, event.get("subtitle").getAsString());
        }
        for (String key : sounds.keySet()) {
            if (key.startsWith("creature.")) assertTrue(CreatureSoundCatalog.all().contains(key), "stray event " + key);
        }
    }

    @Test
    void filesMatchTheCatalogAndAreMonoVorbisAt44k() throws IOException {
        Set<String> expected = new TreeSet<>();
        for (String cue : CreatureSoundCatalog.all()) expected.add(CreatureSoundCatalog.soundPath(cue) + ".ogg");
        Set<String> found = new TreeSet<>();
        try (Stream<Path> files = Files.walk(SOUND_ROOT.resolve("creatures"))) {
            files.filter(Files::isRegularFile).forEach(f ->
                    found.add(SOUND_ROOT.relativize(f).toString().replace('\\', '/')));
        }
        assertEquals(expected, found);
        for (String rel : found) {
            byte[] b = Files.readAllBytes(SOUND_ROOT.resolve(rel));
            assertEquals("OggS", new String(b, 0, 4, StandardCharsets.US_ASCII), rel);
            int id = indexOf(b, "\u0001vorbis".getBytes(StandardCharsets.ISO_8859_1));
            assertTrue(id > 0, rel + " has no Vorbis identification header");
            int channels = b[id + 11] & 0xFF;
            int rate = (b[id + 12] & 0xFF) | (b[id + 13] & 0xFF) << 8 | (b[id + 14] & 0xFF) << 16 | (b[id + 15] & 0xFF) << 24;
            assertEquals(1, channels, rel + " must be mono");
            assertEquals(44100, rate, rel + " must be 44.1 kHz");
        }
    }

    @Test
    void soundPathSplitsTheCue() {
        assertEquals("creatures/flying_bison/ambient", CreatureSoundCatalog.soundPath("creature.flying_bison.ambient"));
        assertThrows(IllegalArgumentException.class, () -> CreatureSoundCatalog.soundPath("fire.fire_fists_release"));
    }

    private static int indexOf(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= hay.length; i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }
}
