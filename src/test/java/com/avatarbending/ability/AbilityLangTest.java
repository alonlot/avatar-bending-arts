package com.avatarbending.ability;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Lang-file completeness (Plan 1D task 17). Scrolls, the radial wheel, kill messages and the
 * ability descriptions all read {@code en_us.json}; a missing key shows the raw key in game, and a
 * stray one is dead text that hides a renamed id. Checked here, without a game:
 * <ul>
 *   <li>the file is valid JSON and has no duplicate key (Gson's tree parser silently keeps the last
 *       of two equal keys, so the raw text is streamed token by token);</li>
 *   <li>every registered ability has a non-blank {@code ability.avatarbending.<name>} and
 *       {@code .desc}, and no {@code ability.*} key names an id that is not registered;</li>
 *   <li>every entity type in {@code FireEntities} has {@code entity.avatarbending.<id>}, and every
 *       item in {@code ModItems} has {@code item.avatarbending.<id>} (read from the registration
 *       statements in the source, because the {@code DeferredRegister}s need a running game);</li>
 *   <li>no {@code entity.avatarbending.*} / {@code item.avatarbending.*} key is stale. "Registered"
 *       means a {@code register("name", ...)} call in ANY file under {@code registry/} (other plans
 *       register their entities and items in their own element classes: water's mass entity, air's
 *       prayer beads, fire-world's sunstone...), and the sub-keys {@code .lore}, {@code .desc},
 *       {@code .description} and {@code .tooltip} belong to their base name.</li>
 *   <li>the custom damage type's death messages exist.</li>
 * </ul>
 */
class AbilityLangTest {

    private static final String PREFIX_ABILITY = "ability.avatarbending.";
    private static final Path LANG = Paths.get("src", "main", "resources", "assets", "avatarbending",
            "lang", "en_us.json");
    private static final Path REGISTRY_DIR = Paths.get("src", "main", "java", "com", "avatarbending", "registry");
    /** Sub-keys that hang off an item/entity name (tooltip lines etc.) and are not names of their own. */
    private static final List<String> SUB_KEY_SUFFIXES = List.of(".lore", ".desc", ".description", ".tooltip");
    private static final Path ENTITIES_SRC = Paths.get("src", "main", "java", "com", "avatarbending",
            "registry", "FireEntities.java");
    private static final Path ITEMS_SRC = Paths.get("src", "main", "java", "com", "avatarbending",
            "registry", "ModItems.java");
    private static final Path DAMAGE_TYPES = Paths.get("src", "main", "resources", "data", "avatarbending",
            "damage_type");

    /** The entity registrations of {@code FireEntities}, pinned: a new entity must add its lang key AND its name here. */
    private static final Set<String> EXPECTED_ENTITIES = Set.of(
            "fire_projectile", "fire_blade_disc", "fire_kick_wave", "fire_crescent", "blazing_ring_construct", "blazing_ring_flames", "fire_pillar_construct", "camp_ring_construct", "fire_dart", "fire_redirect_blast", "fire_volley",
            "fire_whip", "flame_shield_construct", "flame_charge_construct", "jet_propulsion_construct",
            "fire_breath", "lightning_bolt_construct",
            // Plan 1E (merge of master into phase-1e): Mai's thrown stiletto.
            "stiletto",
            // lane-fire: Ran and Shaw, the dragon masters of the Sun-Blessed Peak rite.
            "sun_dragon");

    /** The item registrations of {@code ModItems} (Plan 1E owns the other scrolls and items). */
    private static final Set<String> EXPECTED_ITEMS = Set.of("scroll_fire_fists");

    private static String raw;
    private static JsonObject lang;

    @BeforeAll
    static void load() throws IOException {
        raw = Files.readString(LANG, StandardCharsets.UTF_8);
        lang = JsonParser.parseString(raw).getAsJsonObject();
    }

    private static String text(String key) {
        return lang.has(key) && lang.get(key).isJsonPrimitive() ? lang.get(key).getAsString() : null;
    }

    private static void assertKey(String key) {
        String value = text(key);
        assertNotNull(value, "missing lang key: " + key);
        assertFalse(value.isBlank(), "blank lang text for key: " + key);
    }

    private static Set<String> registrationNames(Path source, String registerCall) throws IOException {
        String code = Files.readString(source, StandardCharsets.UTF_8);
        Matcher m = Pattern.compile(registerCall + "\\s*\\(\\s*\"([a-z0-9_]+)\"").matcher(code);
        Set<String> names = new TreeSet<>();
        while (m.find()) {
            assertTrue(names.add(m.group(1)), "registered twice in " + source + ": " + m.group(1));
        }
        return names;
    }

    /**
     * Every name registered by a {@code <anything>.register("name"} (or {@code registerFoo("name"}) call in every {@code registry/*.java}
     * file: entities, items, particles, blocks, whichever plan owns the file. Duplicates across files are
     * allowed here (an item and its entity may share a name); duplicate LANG keys are checked elsewhere.
     */
    private static Set<String> allRegisteredNames(Path registryDir) throws IOException {
        Pattern call = Pattern.compile("\\bregister\\w*\\s*\\(\\s*\"([a-z0-9_]+)\"");
        Set<String> names = new TreeSet<>();
        try (var files = Files.list(registryDir)) {
            for (Path source : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                Matcher m = call.matcher(Files.readString(source, StandardCharsets.UTF_8));
                while (m.find()) names.add(m.group(1));
            }
        }
        return names;
    }

    /** The base name of an entity/item key tail: {@code prayer_beads.lore} and {@code prayer_beads} both give {@code prayer_beads}. */
    private static String baseName(String tail) {
        for (String suffix : SUB_KEY_SUFFIXES) {
            if (tail.endsWith(suffix) && tail.length() > suffix.length()) {
                return tail.substring(0, tail.length() - suffix.length());
            }
        }
        return tail;
    }

    /** The lang keys that name no registered entity/item, given the registered names. Pure, so the proofs can feed it ghosts. */
    static List<String> staleEntityOrItemKeys(Iterable<String> langKeys, Set<String> registered) {
        List<String> stale = new ArrayList<>();
        for (String key : langKeys) {
            for (String prefix : new String[] {"entity.avatarbending.", "item.avatarbending."}) {
                if (!key.startsWith(prefix)) continue;
                String base = baseName(key.substring(prefix.length()));
                // A sub-key may be shared by a family of colour/variant items (sand_vial.lore serves
                // sand_vial_red, sand_vial_blue, ...): live when some registered name is base_<variant>.
                boolean family = !key.substring(prefix.length()).equals(base)
                        && registered.stream().anyMatch(r -> r.startsWith(base + "_"));
                if (!registered.contains(base) && !family) stale.add(key);
            }
        }
        return stale;
    }

    // ------------------------------------------------------------------ the file itself

    @Test
    void theFileIsValidJsonWithOnlyStringValues() {
        assertTrue(lang.size() > 60, "suspiciously small lang file: " + lang.size());
        lang.entrySet().forEach(e -> assertTrue(e.getValue().isJsonPrimitive()
                && e.getValue().getAsJsonPrimitive().isString(), "not a string value: " + e.getKey()));
    }

    @Test
    void noKeyAppearsTwice() throws IOException {
        List<String> duplicates = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        try (JsonReader reader = new JsonReader(new StringReader(raw))) {
            reader.setLenient(false);
            reader.beginObject();
            while (reader.peek() != JsonToken.END_OBJECT) {
                String name = reader.nextName();
                if (!seen.add(name)) duplicates.add(name);
                reader.skipValue();
            }
            reader.endObject();
            assertEquals(JsonToken.END_DOCUMENT, reader.peek(), "trailing content after the object");
        }
        assertTrue(duplicates.isEmpty(), "duplicate lang keys: " + duplicates);
        assertEquals(seen.size(), lang.size());
    }

    // ------------------------------------------------------------------ abilities

    @Test
    void everyRegisteredAbilityHasANameAndADescription() {
        Abilities.bootstrap();
        assertFalse(Abilities.REGISTRY.all().isEmpty());
        for (Ability a : Abilities.REGISTRY.all()) {
            assertKey(PREFIX_ABILITY + a.translationKey());
            assertKey(PREFIX_ABILITY + a.translationKey() + ".desc");
        }
    }

    @Test
    void noAbilityKeyRefersToAnUnregisteredId() {
        Abilities.bootstrap();
        Set<String> registered = new HashSet<>();
        for (Ability a : Abilities.REGISTRY.all()) registered.add(a.translationKey());
        List<String> stale = new ArrayList<>();
        for (String key : lang.keySet()) {
            if (!key.startsWith(PREFIX_ABILITY)) continue;
            String name = key.substring(PREFIX_ABILITY.length());
            if (name.endsWith(".desc")) name = name.substring(0, name.length() - ".desc".length());
            if (!registered.contains(name)) stale.add(key);
        }
        assertTrue(stale.isEmpty(), "ability keys for ids that are not registered: " + stale);
    }

    @Test
    void abilityNamesAreShortDisplayNamesAndDescriptionsAreSentences() {
        Abilities.bootstrap();
        for (Ability a : Abilities.REGISTRY.all()) {
            String name = text(PREFIX_ABILITY + a.translationKey());
            String desc = text(PREFIX_ABILITY + a.translationKey() + ".desc");
            assertNotNull(name, a.id());
            assertNotNull(desc, a.id());
            assertTrue(name.length() <= 48, "wheel name too long to draw: " + name);
            assertEquals(name.strip(), name, "stray whitespace in the name of " + a.id());
            assertFalse(name.contains("avatarbending"), "a name that is a raw id: " + name);
            assertTrue(desc.length() > name.length(), "description must say more than the name: " + a.id());
        }
    }

    // ------------------------------------------------------------------ entities and items

    @Test
    void theFireEntityRegistrationsAreTheKnownNineteenAndEachHasAName() throws IOException {
        Set<String> registered = registrationNames(ENTITIES_SRC, "ENTITY_TYPES\\.register");
        assertEquals(EXPECTED_ENTITIES, registered,
                "FireEntities registers a different set of entity types than this test knows: add the new "
                        + "entity's entity.avatarbending.<id> lang key and then its id to EXPECTED_ENTITIES");
        assertEquals(19, registered.size());
        for (String id : registered) assertKey("entity.avatarbending." + id);
    }

    @Test
    void everyRegisteredItemHasAName() throws IOException {
        Set<String> registered = registrationNames(ITEMS_SRC, "ITEMS\\.register");
        assertTrue(registered.containsAll(EXPECTED_ITEMS),
                "ModItems no longer registers the fire items this test knows: " + EXPECTED_ITEMS
                        + " (registered: " + registered + ")");
        // ModItems is shared: other plans append their own items (scrolls, prayer beads, ...). Each needs
        // its name; the set itself is deliberately not pinned here, or every merge would break this test.
        for (String id : registered) assertKey("item.avatarbending." + id);
    }

    @Test
    void noEntityOrItemKeyIsStale() throws IOException {
        Set<String> registered = allRegisteredNames(REGISTRY_DIR);
        // Positive control: the scan must really see the registries (an empty set would call every key stale).
        assertTrue(registered.containsAll(EXPECTED_ENTITIES) && registered.containsAll(EXPECTED_ITEMS),
                "the registry scan lost the fire entities/items: " + registered);
        List<String> stale = staleEntityOrItemKeys(lang.keySet(), registered);
        assertTrue(stale.isEmpty(), "entity/item keys with no registration in any registry/*.java: " + stale);
    }

    /** Fail-first proof of the check itself: a ghost entity, a ghost item and a ghost lore key are stale; real sub-keys are not. */
    @Test
    void theStaleKeyCheckCatchesGhostsAndAcceptsSubKeys() {
        Set<String> registered = Set.of("fire_projectile", "prayer_beads");
        List<String> keys = List.of("entity.avatarbending.fire_projectile", "entity.avatarbending.ghost",
                "item.avatarbending.prayer_beads", "item.avatarbending.prayer_beads.lore",
                "item.avatarbending.prayer_beads.tooltip", "item.avatarbending.phantom.lore",
                "item.avatarbending.phantom", "ability.avatarbending.whatever",
                "item.avatarbending.prayer.lore", "item.avatarbending.prayer");
        // prayer.lore is live (shared by the prayer_beads family); the bare item key prayer is not.
        assertEquals(List.of("entity.avatarbending.ghost", "item.avatarbending.phantom.lore",
                "item.avatarbending.phantom", "item.avatarbending.prayer"), staleEntityOrItemKeys(keys, registered));
    }

    // ------------------------------------------------------------------ damage messages and UI strings

    @Test
    void everyCustomDamageTypeHasItsDeathMessages() throws IOException {
        List<Path> files;
        try (var stream = Files.list(DAMAGE_TYPES)) {
            files = stream.filter(p -> p.toString().endsWith(".json")).toList();
        }
        assertFalse(files.isEmpty(), "no damage types found under " + DAMAGE_TYPES);
        for (Path file : files) {
            JsonObject type = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
            String messageId = type.get("message_id").getAsString();
            assertKey("death.attack." + messageId);            // killed by an environment-less source
            assertKey("death.attack." + messageId + ".player"); // killed while fighting a player
            assertKey("death.attack." + messageId + ".item");   // killed by a player holding an item
        }
    }

    @Test
    void theKeyBindsMessagesAndScreenStringsTheCodeReadsExist() {
        for (String key : new String[] {
                "key.categories.avatarbending", "key.avatarbending.bend", "key.avatarbending.wheel",
                "key.avatarbending.modifier", "screen.avatarbending.radial",
                "message.avatarbending.learned", "message.avatarbending.already_known",
                "message.avatarbending.wrong_element", "message.avatarbending.tier_too_low",
                "message.avatarbending.not_a_bender"}) {
            assertKey(key);
        }
    }
}
