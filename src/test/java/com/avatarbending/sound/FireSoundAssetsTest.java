package com.avatarbending.sound;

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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 12 (extended by lane-fire): the 48 generated fire sound files, their {@code sounds.json} events and their
 * {@code SoundEvent} registrations must agree EXACTLY with the generator's manifest
 * ({@code build_scripts/fire_sounds_manifest.json}, the provenance record and this test's oracle), in
 * both directions: a manifest cue with no file, no event or no registration fails, and so does a file,
 * event or registration that no manifest cue names. The audio files are also checked at the byte level
 * (OGG Vorbis, mono, 44.1 kHz, short enough not to need streaming), without any audio library.
 */
class FireSoundAssetsTest {

    static final Path MANIFEST = Paths.get("build_scripts", "fire_sounds_manifest.json");
    static final Path SOUND_DIR = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds", "fire");
    static final Path SOUNDS_JSON = Paths.get("src", "main", "resources", "assets", "avatarbending", "sounds.json");
    static final Path FIRE_SOUNDS_SRC = Paths.get("src", "main", "java", "com", "avatarbending", "registry", "FireSounds.java");

    /** One manifest cue: name, whether the generator flagged it as a loop, the abilities it names, its length. */
    record ManifestCue(String name, boolean loop, List<String> abilities, double seconds) {}

    static List<ManifestCue> manifest() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(MANIFEST, StandardCharsets.UTF_8)).getAsJsonObject();
        List<ManifestCue> out = new ArrayList<>();
        for (JsonElement e : root.getAsJsonArray("cues")) {
            JsonObject c = e.getAsJsonObject();
            List<String> abilities = new ArrayList<>();
            for (JsonElement a : c.getAsJsonArray("abilities")) abilities.add(a.getAsString());
            out.add(new ManifestCue(c.get("name").getAsString(), c.get("loop").getAsBoolean(), abilities,
                    c.getAsJsonObject("probe").get("actual_seconds").getAsDouble()));
        }
        return out;
    }

    static Set<String> manifestNames() throws IOException {
        Set<String> names = new TreeSet<>();
        for (ManifestCue c : manifest()) names.add(c.name());
        return names;
    }

    // ------------------------------------------------------------------ the oracle itself

    @Test
    void theManifestHoldsThe48CuesAndNoSecret() throws IOException {
        // 44 ability cues (run 1, phase 1E) + 4 world cues (run 2, lane-fire: the Ran and Shaw rite,
        // the awakening brazier, the Dancing Dragon).
        assertEquals(48, manifest().size(), "the manifest is the generator's record of 48 cues");
        assertEquals(48, manifestNames().size(), "manifest cue names must be unique");
        String raw = Files.readString(MANIFEST, StandardCharsets.UTF_8);
        assertFalse(raw.contains("xi-api-key"), "the manifest must not carry request headers");
        assertFalse(Pattern.compile("sk_[A-Za-z0-9]{16,}").matcher(raw).find(), "the manifest must not carry an API key");
        assertFalse(raw.toLowerCase().contains("eleven_key"), "the manifest must not name the key file");
    }

    @Test
    void sevenManifestCuesAreFlaggedAsLoops() throws IOException {
        Set<String> loops = new TreeSet<>();
        for (ManifestCue c : manifest()) if (c.loop()) loops.add(c.name());
        assertEquals(new TreeSet<>(List.of("fire_fists_charge_hold", "fire_stream_roar", "flame_knives_blowtorch_loop",
                "fire_blade_disc_hum", "flame_shield_crackle", "jet_propulsion_thrust", "lightning_charge")), loops);
    }

    // ------------------------------------------------------------------ files <-> manifest

    @Test
    void everyManifestCueHasAnOggFileAndNoFileIsAnOrphan() throws IOException {
        Set<String> names = manifestNames();
        List<String> missing = new ArrayList<>();
        for (String n : names) {
            if (!Files.isRegularFile(SOUND_DIR.resolve(n + ".ogg"))) missing.add(n + ".ogg");
        }
        assertTrue(missing.isEmpty(), "manifest cues with no .ogg under " + SOUND_DIR + ": " + missing);
        Set<String> files = new TreeSet<>();
        try (Stream<Path> s = Files.list(SOUND_DIR)) {
            s.forEach(p -> files.add(p.getFileName().toString()));
        }
        Set<String> expected = new TreeSet<>();
        names.forEach(n -> expected.add(n + ".ogg"));
        Set<String> orphans = new TreeSet<>(files);
        orphans.removeAll(expected);
        assertTrue(orphans.isEmpty(), "files that no manifest cue names: " + orphans);
    }

    // ------------------------------------------------------------------ sounds.json <-> manifest

    @Test
    void soundsJsonHasExactlyOneEventPerManifestCuePointingAtItsFile() throws IOException {
        assertTrue(Files.isRegularFile(SOUNDS_JSON), "sounds.json is missing");
        JsonObject json = JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8)).getAsJsonObject();
        Set<String> fireEvents = new TreeSet<>();
        for (String key : json.keySet()) if (key.startsWith("fire.")) fireEvents.add(key.substring("fire.".length()));
        Set<String> names = manifestNames();
        Set<String> missing = new TreeSet<>(names);
        missing.removeAll(fireEvents);
        Set<String> orphans = new TreeSet<>(fireEvents);
        orphans.removeAll(names);
        assertTrue(missing.isEmpty(), "manifest cues with no sounds.json event fire.<name>: " + missing);
        assertTrue(orphans.isEmpty(), "sounds.json fire.* events that no manifest cue names: " + orphans);
        for (String n : names) {
            JsonObject event = json.getAsJsonObject("fire." + n);
            JsonArray sounds = event.getAsJsonArray("sounds");
            assertEquals(1, sounds.size(), n + ": one sound (a sounds list is a random choice, never a layer)");
            JsonElement s = sounds.get(0);
            String name = s.isJsonObject() ? s.getAsJsonObject().get("name").getAsString() : s.getAsString();
            assertEquals("avatarbending:fire/" + n, name, n + ": the sound name must be the namespaced path under sounds/");
        }
    }

    // ------------------------------------------------------------------ FireSounds registrations

    /** The cue names {@code registry/FireSounds.java} lists in its {@code CUE_NAMES = { ... };} initialiser. */
    static Set<String> registeredNames() throws IOException {
        assertTrue(Files.isRegularFile(FIRE_SOUNDS_SRC), "registry/FireSounds.java is missing");
        String src = Files.readString(FIRE_SOUNDS_SRC, StandardCharsets.UTF_8);
        Matcher block = Pattern.compile("CUE_NAMES\\s*=\\s*\\{([^}]*)\\}", Pattern.DOTALL).matcher(src);
        assertTrue(block.find(), "FireSounds must declare CUE_NAMES = { ... }");
        Set<String> out = new TreeSet<>();
        Matcher lit = Pattern.compile("\"([a-z0-9_]+)\"").matcher(block.group(1));
        while (lit.find()) assertTrue(out.add(lit.group(1)), "duplicate registration " + lit.group(1));
        return out;
    }

    @Test
    void fireSoundsRegistersExactlyTheManifestCues() throws IOException {
        Set<String> names = manifestNames();
        Set<String> registered = registeredNames();
        Set<String> missing = new TreeSet<>(names);
        missing.removeAll(registered);
        Set<String> orphans = new TreeSet<>(registered);
        orphans.removeAll(names);
        assertTrue(missing.isEmpty(), "manifest cues FireSounds does not register: " + missing);
        assertTrue(orphans.isEmpty(), "FireSounds registers names no manifest cue has: " + orphans);
        String src = Files.readString(FIRE_SOUNDS_SRC, StandardCharsets.UTF_8);
        assertTrue(src.contains("createVariableRangeEvent"), "events must be variable-range sound events");
        assertTrue(src.contains("\"fire.\""), "the event path must be fire.<cue>");
    }

    // ------------------------------------------------------------------ the audio bytes

    /** What the Vorbis identification header and the last Ogg page say about a file. */
    record OggInfo(int channels, int sampleRate, double seconds) {}

    /** Parses an Ogg Vorbis stream's first page (identification header) and last page (granule = samples). */
    static OggInfo parseOgg(byte[] b) {
        assertTrue(b.length > 64, "file too small to be an OGG stream");
        assertEquals("OggS", new String(b, 0, 4, StandardCharsets.US_ASCII), "no OggS capture pattern");
        int segments = b[26] & 0xFF;
        int pos = 27 + segments;
        assertEquals(0x01, b[pos] & 0xFF, "first packet is not a Vorbis identification header");
        assertEquals("vorbis", new String(b, pos + 1, 6, StandardCharsets.US_ASCII), "not Vorbis audio");
        int channels = b[pos + 11] & 0xFF;
        int rate = (b[pos + 12] & 0xFF) | (b[pos + 13] & 0xFF) << 8 | (b[pos + 14] & 0xFF) << 16 | (b[pos + 15] & 0xFF) << 24;
        int last = -1;
        for (int i = b.length - 27; i >= 0; i--) {
            if (b[i] == 'O' && b[i + 1] == 'g' && b[i + 2] == 'g' && b[i + 3] == 'S') {
                last = i;
                break;
            }
        }
        assertTrue(last > 0, "no final Ogg page");
        long granule = 0;
        for (int i = 7; i >= 0; i--) granule = (granule << 8) | (b[last + 6 + i] & 0xFF);
        return new OggInfo(channels, rate, granule / (double) rate);
    }

    @Test
    void everyFileIsMono44kVorbisUnderAboutThreeSeconds() throws IOException {
        List<String> problems = new ArrayList<>();
        for (ManifestCue c : manifest()) {
            Path file = SOUND_DIR.resolve(c.name() + ".ogg");
            if (!Files.isRegularFile(file)) {
                problems.add(c.name() + ": file missing");
                continue;
            }
            OggInfo info = parseOgg(Files.readAllBytes(file));
            if (info.channels() != 1) problems.add(c.name() + ": " + info.channels() + " channels (positional sound needs mono)");
            if (info.sampleRate() != 44100) problems.add(c.name() + ": sample rate " + info.sampleRate());
            // Ability cues stay under ~3 s; the rite's one enveloping-fire swell may run to 4 s (a world
            // moment heard once, still well under the length that would need streaming).
            double max = c.name().startsWith("ran_shaw_") ? 4.1 : 3.1;
            if (info.seconds() > max || info.seconds() < 0.3) problems.add(c.name() + ": duration " + info.seconds() + " s");
            if (Math.abs(info.seconds() - c.seconds()) > 0.15) {
                problems.add(c.name() + ": file is " + info.seconds() + " s but the manifest says " + c.seconds());
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void theOggParserRejectsNonOggAndWrongFormats() {
        assertThrows(AssertionError.class, () -> parseOgg(new byte[100]), "zeros are not an OGG stream");
        byte[] mp3ish = new byte[100];
        mp3ish[0] = 'I';
        mp3ish[1] = 'D';
        mp3ish[2] = '3';
        assertThrows(AssertionError.class, () -> parseOgg(mp3ish));
    }

    /** Cue name to its length in 20 Hz ticks (rounded), for the loop clip-length test. */
    static Map<String, Integer> durationTicks() throws IOException {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (ManifestCue c : manifest()) {
            OggInfo info = parseOgg(Files.readAllBytes(SOUND_DIR.resolve(c.name() + ".ogg")));
            out.put(c.name(), (int) Math.round(info.seconds() * 20.0));
        }
        return out;
    }
}
