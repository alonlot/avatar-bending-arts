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
 *   <li>the custom damage type's death messages exist.</li>
 * </ul>
 */
class AbilityLangTest {

    private static final String PREFIX_ABILITY = "ability.avatarbending.";
    private static final Path LANG = Paths.get("src", "main", "resources", "assets", "avatarbending",
            "lang", "en_us.json");
    private static final Path ENTITIES_SRC = Paths.get("src", "main", "java", "com", "avatarbending",
            "registry", "FireEntities.java");
    private static final Path ITEMS_SRC = Paths.get("src", "main", "java", "com", "avatarbending",
            "registry", "ModItems.java");
    private static final Path DAMAGE_TYPES = Paths.get("src", "main", "resources", "data", "avatarbending",
            "damage_type");

    /** The entity registrations of {@code FireEntities}, pinned: a new entity must add its lang key AND its name here. */
    private static final Set<String> EXPECTED_ENTITIES = Set.of(
            "fire_projectile", "fire_blade_disc", "blazing_ring_construct", "fire_dart", "fire_volley",
            "fire_whip", "flame_shield_construct", "flame_charge_construct", "jet_propulsion_construct",
            "fire_breath", "lightning_bolt_construct");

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
    void theFireEntityRegistrationsAreTheKnownElevenAndEachHasAName() throws IOException {
        Set<String> registered = registrationNames(ENTITIES_SRC, "ENTITY_TYPES\\.register");
        assertEquals(EXPECTED_ENTITIES, registered,
                "FireEntities registers a different set of entity types than this test knows: add the new "
                        + "entity's entity.avatarbending.<id> lang key and then its id to EXPECTED_ENTITIES");
        assertEquals(11, registered.size());
        for (String id : registered) assertKey("entity.avatarbending." + id);
    }

    @Test
    void everyRegisteredItemHasAName() throws IOException {
        Set<String> registered = registrationNames(ITEMS_SRC, "ITEMS\\.register");
        assertEquals(EXPECTED_ITEMS, registered,
                "ModItems registers different items than this test knows (Plan 1E adds scrolls: add their "
                        + "item.avatarbending.<id> lang keys and their ids to EXPECTED_ITEMS)");
        for (String id : registered) assertKey("item.avatarbending." + id);
    }

    @Test
    void noEntityOrItemKeyIsStale() throws IOException {
        Set<String> entities = registrationNames(ENTITIES_SRC, "ENTITY_TYPES\\.register");
        Set<String> items = registrationNames(ITEMS_SRC, "ITEMS\\.register");
        List<String> stale = new ArrayList<>();
        for (String key : lang.keySet()) {
            if (key.startsWith("entity.avatarbending.") && !entities.contains(key.substring("entity.avatarbending.".length()))) {
                stale.add(key);
            }
            if (key.startsWith("item.avatarbending.") && !items.contains(key.substring("item.avatarbending.".length()))) {
                stale.add(key);
            }
        }
        assertTrue(stale.isEmpty(), "entity/item keys with no registration: " + stale);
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
