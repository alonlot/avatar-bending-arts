package com.avatarbending.core.water;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The ElevenLabs gear/culture cues (Plan 2B) agree EXACTLY with their generator's manifest
 * ({@code build_scripts/water/water_gear_sounds_manifest.json}, the test oracle): every manifest cue
 * succeeded, is a catalog cue, has its mono 44.1 kHz Vorbis OGG at the shared layout path
 * ({@code water.a.b -> sounds/water/a/b.ogg}), and sounds.json plays that file; and no gear OGG
 * exists that the manifest does not name.
 */
class WaterGearSoundAssetsTest {
    static final Path MANIFEST = Paths.get("build_scripts", "water", "water_gear_sounds_manifest.json");
    static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");
    static final Set<String> GEAR_DIRS = Set.of("item", "ice_dodging");

    static JsonObject cues() throws IOException {
        return JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonObject("cues");
    }

    static Path oggFor(String cue) {
        return ASSETS.resolve("sounds").resolve(String.join("/", cue.split("\\.")) + ".ogg");
    }

    @Test
    void theManifestHoldsEveryItemAndCultureCueAndNoSecret() throws IOException {
        assertEquals(new HashSet<>(WaterSoundCatalog.ITEM_AND_CULTURE), cues().keySet(),
                "every item/culture cue is generated exactly once and recorded");
        String raw = Files.readString(MANIFEST, StandardCharsets.UTF_8);
        assertFalse(raw.contains("xi-api-key"), "the manifest must not carry request headers");
        assertFalse(Pattern.compile("sk_[A-Za-z0-9]{16,}").matcher(raw).find(), "no API key in the manifest");
        cues().entrySet().forEach(e -> assertTrue(e.getValue().getAsJsonObject().get("success").getAsBoolean(),
                e.getKey() + " is not a successful generation"));
    }

    @Test
    void everyManifestCueIsAMono44kVorbisFileThatSoundsJsonPlays() throws IOException {
        String sounds = Files.readString(ASSETS.resolve("sounds.json"), StandardCharsets.UTF_8);
        for (String cue : cues().keySet()) {
            Path ogg = oggFor(cue);
            assertTrue(Files.isRegularFile(ogg), "missing " + ogg);
            byte[] b = Files.readAllBytes(ogg);
            assertArrayEquals("OggS".getBytes(StandardCharsets.US_ASCII), java.util.Arrays.copyOf(b, 4), ogg + " is not Ogg");
            // First page carries the Vorbis identification header: "\1vorbis", version(4), channels(1), rate(4 LE)
            int at = indexOf(b, new byte[] {1, 'v', 'o', 'r', 'b', 'i', 's'});
            assertTrue(at > 0, ogg + " is not Vorbis");
            int channels = b[at + 11] & 0xff;
            int rate = (b[at + 12] & 0xff) | (b[at + 13] & 0xff) << 8 | (b[at + 14] & 0xff) << 16 | (b[at + 15] & 0xff) << 24;
            assertEquals(1, channels, ogg + " must be mono");
            assertEquals(44100, rate, ogg + " must be 44.1 kHz");
            String name = "avatarbending:" + String.join("/", cue.split("\\."));
            assertTrue(sounds.contains("\"name\": \"" + name + "\""), "sounds.json does not play " + name);
        }
    }

    @Test
    void noGearOggIsAnOrphan() throws IOException {
        Set<String> names = cues().keySet();
        for (String dir : GEAR_DIRS) {
            Path d = ASSETS.resolve("sounds/water/" + dir);
            if (!Files.isDirectory(d)) continue;
            try (Stream<Path> files = Files.list(d)) {
                files.forEach(f -> {
                    String file = f.getFileName().toString();
                    String cue = "water." + dir + "." + file.substring(0, file.length() - 4);
                    assertTrue(names.contains(cue), "orphan audio file " + f + " (no manifest cue " + cue + ")");
                });
            }
        }
    }

    private static int indexOf(byte[] hay, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= Math.min(hay.length, 512); i++) {
            for (int j = 0; j < needle.length; j++) if (hay[i + j] != needle[j]) continue outer;
            return i;
        }
        return -1;
    }
}
