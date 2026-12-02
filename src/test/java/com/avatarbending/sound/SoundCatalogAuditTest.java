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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Cross-catalog invariants of the whole sound layer (the per-element {@code *SoundAssetsTest}s keep checking
 * their own manifest in depth; this test never replaces them). Pure file and JSON checks, no Minecraft.
 *
 * <ul>
 *   <li>every {@code sounds.json} event has its .ogg files (or, for an alias, a real target event);
 *   <li>every .ogg under {@code sounds/} is named by some {@code sounds.json} event;
 *   <li>every event is in a build_scripts manifest, except a short documented allow-list;
 *   <li>every .ogg is Vorbis, mono, 44.1 kHz (identification header read directly);
 *   <li>every ability id (lang key) has a cast-beat cue in its element's catalog.
 * </ul>
 *
 * The full audit with the gap list is {@code docs/superpowers/sdd/sound-audit/report.md}, produced by
 * {@code build_scripts/audit_sounds.py}.
 */
class SoundCatalogAuditTest {

    private static final Path ASSETS = Paths.get("src", "main", "resources", "assets", "avatarbending");
    private static final Path SOUNDS_JSON = ASSETS.resolve("sounds.json");
    private static final Path SOUND_DIR = ASSETS.resolve("sounds");
    private static final Path LANG = ASSETS.resolve("lang").resolve("en_us.json");
    private static final Path BUILD = Paths.get("build_scripts");
    private static final Path JAVA = Paths.get("src", "main", "java", "com", "avatarbending");

    /**
     * Events that deliberately have no manifest entry of their own: the earth "hero" cues are redirects that
     * point at the .ogg of another earth cue (ruling P-16: one file, two names), so the manifest holds the file
     * once under its family-cue name. Each entry is checked below to still be a pure redirect.
     */
    private static final Set<String> NO_MANIFEST_ALLOW_LIST = Set.of(
            "earth.hero.badgermole_rumble", "earth.hero.earth_grind_loop", "earth.hero.earth_release",
            "earth.hero.earthquake_thud", "earth.hero.metal_groan_ping", "earth.hero.sand_hiss",
            "earth.hero.seismic_pulse");

    /**
     * Abilities with no cast-beat cue in their element's catalog today. See
     * docs/superpowers/sdd/sound-audit/report.md (GAP LIST). Empty: every ability has at least one. When a gap
     * appears, add the id here with a comment; when it is filled the test forces its removal.
     */
    private static final Set<String> KNOWN_GAPS = Set.of();

    // ------------------------------------------------------------------ sounds.json model

    record Event(String id, List<String> files, List<String> aliases) {}

    private static JsonObject soundsJson() throws IOException {
        return JsonParser.parseString(Files.readString(SOUNDS_JSON, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Map<String, Event> events() throws IOException {
        Map<String, Event> out = new TreeMap<>();
        for (Map.Entry<String, JsonElement> e : soundsJson().entrySet()) {
            List<String> files = new ArrayList<>();
            List<String> aliases = new ArrayList<>();
            for (JsonElement s : e.getValue().getAsJsonObject().getAsJsonArray("sounds")) {
                String name = s.isJsonObject() ? s.getAsJsonObject().get("name").getAsString() : s.getAsString();
                boolean alias = s.isJsonObject() && s.getAsJsonObject().has("type")
                        && "event".equals(s.getAsJsonObject().get("type").getAsString());
                String local = name.substring(name.indexOf(':') + 1);
                (alias ? aliases : files).add(local);
            }
            out.put(e.getKey(), new Event(e.getKey(), files, aliases));
        }
        return out;
    }

    private static Set<String> oggStems() throws IOException {
        Set<String> stems = new TreeSet<>();
        try (Stream<Path> s = Files.walk(SOUND_DIR)) {
            s.filter(p -> p.toString().endsWith(".ogg")).forEach(p -> {
                String rel = SOUND_DIR.relativize(p).toString().replace('\\', '/');
                stems.add(rel.substring(0, rel.length() - ".ogg".length()));
            });
        }
        return stems;
    }

    // ------------------------------------------------------------------ files <-> sounds.json

    @Test
    void everySoundsJsonEventHasItsOggFiles() throws IOException {
        Map<String, Event> events = events();
        assertFalse(events.isEmpty(), "sounds.json has no events");
        List<String> problems = new ArrayList<>();
        for (Event e : events.values()) {
            if (e.files().isEmpty() && e.aliases().isEmpty()) problems.add(e.id() + ": no sounds");
            for (String f : e.files()) {
                if (!Files.isRegularFile(SOUND_DIR.resolve(f + ".ogg"))) problems.add(e.id() + ": missing sounds/" + f + ".ogg");
            }
            for (String a : e.aliases()) {
                if (!events.containsKey(a)) problems.add(e.id() + ": alias target event " + a + " does not exist");
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void everyOggUnderSoundsIsReferencedBySoundsJson() throws IOException {
        Set<String> referenced = new TreeSet<>();
        for (Event e : events().values()) referenced.addAll(e.files());
        Set<String> orphans = new TreeSet<>(oggStems());
        orphans.removeAll(referenced);
        assertTrue(orphans.isEmpty(), "ogg files no sounds.json event points at: " + orphans);
    }

    // ------------------------------------------------------------------ sounds.json <-> manifests

    private static JsonObject json(Path p) throws IOException {
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** Every event name the generators' manifests account for (the manifests are the test oracles). */
    private static Set<String> manifestEvents(Map<String, Event> events) throws IOException {
        Set<String> out = new TreeSet<>();
        for (JsonElement c : json(BUILD.resolve("fire_sounds_manifest.json")).getAsJsonArray("cues")) {
            out.add("fire." + c.getAsJsonObject().get("name").getAsString());
        }
        for (JsonElement c : json(BUILD.resolve("fire_shouts_manifest.json")).getAsJsonArray("shouts")) {
            out.add("fire_shout." + c.getAsJsonObject().get("name").getAsString());
        }
        JsonObject water = json(BUILD.resolve("water_sounds_manifest.json"));
        for (JsonElement c : water.getAsJsonArray("cues")) out.add(c.getAsJsonObject().get("cue").getAsString());
        for (JsonElement c : water.getAsJsonArray("references")) out.add(c.getAsJsonObject().get("cue").getAsString());
        for (JsonElement c : json(BUILD.resolve("earth").resolve("earth_sounds_manifest.json")).getAsJsonArray("cues")) {
            out.add(c.getAsJsonObject().get("name").getAsString());
        }
        for (JsonElement c : json(BUILD.resolve("air").resolve("air_sounds_manifest.json")).getAsJsonArray("cues")) {
            out.add("air." + c.getAsJsonObject().get("name").getAsString());
        }
        for (JsonElement c : json(BUILD.resolve("creatures").resolve("creature_sounds_manifest.json")).getAsJsonArray("cues")) {
            out.add(c.getAsJsonObject().get("name").getAsString());
        }
        // NPC barks: the manifest lists lines (files), the event is npc.<nation>.<voice>.<situation> over them.
        Set<String> npcLines = new TreeSet<>();
        JsonArray lines = json(BUILD.resolve("npc").resolve("npc_barks_manifest.json")).getAsJsonArray("lines");
        for (JsonElement l : lines) {
            String sound = l.getAsJsonObject().get("sound").getAsString();
            npcLines.add(sound.substring(sound.indexOf(':') + 1));
        }
        for (Event e : events.values()) {
            if (e.id().startsWith("npc.") && !e.files().isEmpty() && npcLines.containsAll(e.files())) out.add(e.id());
        }
        return out;
    }

    @Test
    void everySoundsJsonEventIsInAManifestOrDocumentedAllowList() throws IOException {
        Map<String, Event> events = events();
        Set<String> manifest = manifestEvents(events);
        Set<String> missing = new TreeSet<>(events.keySet());
        missing.removeAll(manifest);
        missing.removeAll(NO_MANIFEST_ALLOW_LIST);
        assertTrue(missing.isEmpty(), "sounds.json events in no manifest (and not in the allow-list): " + missing);
    }

    @Test
    void theManifestAllowListIsExactlyTheEventsThatAreStillRedirects() throws IOException {
        Map<String, Event> events = events();
        Set<String> manifest = manifestEvents(events);
        // files that manifest-backed events own
        Set<String> manifestFiles = new TreeSet<>();
        for (Event e : events.values()) if (manifest.contains(e.id())) manifestFiles.addAll(e.files());
        for (String id : NO_MANIFEST_ALLOW_LIST) {
            Event e = events.get(id);
            assertNotNull(e, id + " is on the allow-list but is not in sounds.json (remove it)");
            assertFalse(manifest.contains(id), id + " now has a manifest entry (remove it from the allow-list)");
            assertFalse(e.files().isEmpty(), id + " must point at a file");
            assertTrue(manifestFiles.containsAll(e.files()),
                    id + " is not a redirect to a manifest cue's file; it needs its own manifest entry");
        }
    }

    // ------------------------------------------------------------------ the audio bytes

    /** Channels and sample rate from the Vorbis identification header (first packet of the first Ogg page). */
    private static int[] vorbisHeader(byte[] b, String name) {
        assertTrue(b.length > 64, name + ": file too small to be an OGG stream");
        assertEquals("OggS", new String(b, 0, 4, StandardCharsets.US_ASCII), name + ": no OggS capture pattern");
        int pos = 27 + (b[26] & 0xFF);
        assertEquals(0x01, b[pos] & 0xFF, name + ": first packet is not a Vorbis identification header");
        assertEquals("vorbis", new String(b, pos + 1, 6, StandardCharsets.US_ASCII), name + ": not Vorbis audio");
        int channels = b[pos + 11] & 0xFF;
        int rate = (b[pos + 12] & 0xFF) | (b[pos + 13] & 0xFF) << 8 | (b[pos + 14] & 0xFF) << 16 | (b[pos + 15] & 0xFF) << 24;
        return new int[] {channels, rate};
    }

    @Test
    void everyOggIsMonoVorbisAt44100Hz() throws IOException {
        List<String> problems = new ArrayList<>();
        for (String stem : oggStems()) {
            int[] h = vorbisHeader(Files.readAllBytes(SOUND_DIR.resolve(stem + ".ogg")), stem);
            if (h[0] != 1) problems.add(stem + ": " + h[0] + " channels (positional sound needs mono)");
            if (h[1] != 44100) problems.add(stem + ": sample rate " + h[1]);
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    // ------------------------------------------------------------------ abilities

    private static List<String> abilityIds() throws IOException {
        List<String> ids = new ArrayList<>();
        String prefix = "ability.avatarbending.";
        for (String k : json(LANG).keySet()) {
            if (k.startsWith(prefix) && !k.endsWith(".desc")) ids.add(k.substring(prefix.length()));
        }
        ids.sort(null);
        return ids;
    }

    /** The shortest other id this one extends at an underscore boundary, else itself (the family root). */
    private static String familyRoot(String id, List<String> ids) {
        String best = null;
        for (String o : ids) {
            if (!o.equals(id) && id.startsWith(o + "_") && (best == null || o.length() < best.length())) best = o;
        }
        return best == null ? id : best;
    }

    private static List<String> quoted(String listBody) {
        List<String> out = new ArrayList<>();
        Matcher m = Pattern.compile("\"([a-z0-9_]+)\"").matcher(listBody);
        while (m.find()) out.add(m.group(1));
        return out;
    }

    private static List<String> familiesOf(Path source) throws IOException {
        Matcher m = Pattern.compile("FAMILIES\\s*=\\s*List\\.of\\(([^)]*)\\)", Pattern.DOTALL)
                .matcher(Files.readString(source, StandardCharsets.UTF_8));
        assertTrue(m.find(), source + " must declare FAMILIES = List.of(...)");
        return quoted(m.group(1));
    }

    /** Ability ids that have no cast-beat cue (windup, release, loop, charge, cast, ...) in their element catalog. */
    private static Set<String> uncoveredAbilities() throws IOException {
        List<String> ids = abilityIds();
        JsonObject sounds = soundsJson();
        List<String> earth = familiesOf(JAVA.resolve("core/earth/EarthSoundNames.java"));
        List<String> water = familiesOf(JAVA.resolve("core/water/WaterSoundCatalog.java"));

        // fire: FireCueTable cue("<ability>.<beat>") plus variant("<id>", "<root>")
        String fireSrc = Files.readString(JAVA.resolve("core/sound/FireCueTable.java"), StandardCharsets.UTF_8);
        Map<String, Set<String>> fireBeats = new HashMap<>();
        Matcher cm = Pattern.compile("\\b(?:cue|loopCue)\\(\"([a-z0-9_]+)\\.([a-z_]+)\"").matcher(fireSrc);
        while (cm.find()) fireBeats.computeIfAbsent(cm.group(1), k -> new TreeSet<>()).add(cm.group(2));
        Map<String, String> fireVariant = new HashMap<>();
        Matcher vm = Pattern.compile("\\bvariant\\(\"([a-z0-9_]+)\",\\s*\"([a-z0-9_]+)\"\\)").matcher(fireSrc);
        while (vm.find()) fireVariant.put(vm.group(1), vm.group(2));
        Set<String> fireCast = Set.of("cast", "charged_cast", "charge", "jab", "loop", "windup", "release", "start", "spiral", "pulse");

        // air: AirCueTable row("<cue>", BEAT, "<ability>", ...)
        String airSrc = Files.readString(JAVA.resolve("core/sound/AirCueTable.java"), StandardCharsets.UTF_8);
        Map<String, Set<String>> airBeats = new HashMap<>();
        Matcher rm = Pattern.compile("\\brow\\(\"([a-z0-9_]+)\",\\s*([A-Z]+),\\s*([^)]*)\\)").matcher(airSrc);
        while (rm.find()) {
            if (rm.group(2).equals("IMPACT")) continue;
            for (String a : quoted(rm.group(3))) airBeats.computeIfAbsent(a, k -> new TreeSet<>()).add(rm.group(1));
        }

        Set<String> uncovered = new TreeSet<>();
        for (String id : ids) {
            String root = familyRoot(id, ids);
            boolean covered;
            if (earth.contains(root)) {
                covered = sounds.has("earth." + root + ".windup") || sounds.has("earth." + root + ".release");
            } else if (water.contains(root)) {
                covered = sounds.has("water." + root + ".windup") || sounds.has("water." + root + ".release");
            } else if (fireBeats.containsKey(id) || fireBeats.containsKey(root) || fireVariant.containsKey(id)) {
                covered = hasAny(fireBeats.get(id), fireCast) || hasAny(fireBeats.get(fireVariant.getOrDefault(id, root)), fireCast);
            } else {
                covered = airBeats.containsKey(id) || airBeats.containsKey(root);
            }
            if (!covered) uncovered.add(id);
        }
        return uncovered;
    }

    private static boolean hasAny(Set<String> have, Set<String> want) {
        if (have == null) return false;
        for (String b : have) if (want.contains(b)) return true;
        return false;
    }

    @Test
    void theAbilityListAndTheFourElementCatalogsWereParsed() throws IOException {
        List<String> ids = abilityIds();
        assertTrue(ids.size() >= 150, "expected 150+ ability ids in the lang file, found " + ids.size());
        assertTrue(ids.contains("fire_fists") && ids.contains("water_whip") && ids.contains("earth_fists")
                && ids.contains("air_blast") && ids.contains("lavabending_lava_moat"), "core ability ids are missing");
    }

    @Test
    void everyRegisteredAbilityHasASound() throws IOException {
        Set<String> uncovered = uncoveredAbilities();
        Set<String> unexpected = new TreeSet<>(uncovered);
        unexpected.removeAll(KNOWN_GAPS);
        assertTrue(unexpected.isEmpty(), "abilities with no cast-beat cue (fix the catalog, or list them in KNOWN_GAPS "
                + "with a pointer to sound-audit/report.md): " + unexpected);
        Set<String> stale = new TreeSet<>(KNOWN_GAPS);
        stale.removeAll(uncovered);
        assertTrue(stale.isEmpty(), "KNOWN_GAPS lists abilities that now have a sound; remove them: " + stale);
    }
}
