package com.avatarbending.ability;

import com.avatarbending.core.Element;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.BeforeAll;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The key-hint panel's descriptions ({@code hint.avatarbending.<id>} and {@code .charged}) exist
 * for every registered fire ability. The overlay shows nothing for a missing key, so a forgotten
 * hint would silently leave a blank line: this is where it is caught.
 */
class HintLangTest {
    private static final String PREFIX = "hint.avatarbending.";
    private static final String CHARGED = ".charged";
    private static final Path LANG = Paths.get("src", "main", "resources", "assets", "avatarbending",
            "lang", "en_us.json");

    private static JsonObject lang;

    @BeforeAll
    static void load() throws IOException {
        lang = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        Abilities.bootstrap();
    }

    private static String text(String key) {
        return lang.has(key) && lang.get(key).isJsonPrimitive() ? lang.get(key).getAsString() : null;
    }

    /** Fire abilities with no tap hint, or a charge ability with no charged hint. Pure so the proofs can feed it. */
    static List<String> missingHints(Iterable<Ability> abilities, Map<String, String> langText) {
        List<String> missing = new ArrayList<>();
        for (Ability a : abilities) {
            String key = PREFIX + a.translationKey();
            if (blank(langText.get(key))) missing.add(key);
            if (a.usesCharge() && blank(langText.get(key + CHARGED))) missing.add(key + CHARGED);
        }
        return missing;
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static Map<String, String> langMap() {
        Map<String, String> map = new HashMap<>();
        lang.entrySet().forEach(e -> map.put(e.getKey(), e.getValue().getAsString()));
        return map;
    }

    @Test
    void everyFireAbilityHasAHintAndEveryChargeAbilityAChargedHint() {
        List<Ability> fire = Abilities.REGISTRY.forElement(Element.FIRE);
        assertFalse(fire.isEmpty());
        assertTrue(fire.stream().anyMatch(Ability::usesCharge), "positive control: some fire ability charges");
        assertEquals(List.of(), missingHints(fire, langMap()));
    }

    @Test
    void noHintKeyNamesAnUnregisteredAbilityOrAnUnchargedCharge() {
        Map<String, Ability> byName = new HashMap<>();
        for (Ability a : Abilities.REGISTRY.all()) byName.put(a.translationKey(), a);
        List<String> stale = new ArrayList<>();
        for (String key : lang.keySet()) {
            if (!key.startsWith(PREFIX)) continue;
            String name = key.substring(PREFIX.length());
            boolean charged = name.endsWith(CHARGED);
            if (charged) name = name.substring(0, name.length() - CHARGED.length());
            Ability a = byName.get(name);
            if (a == null || (charged && !a.usesCharge())) stale.add(key);
        }
        assertEquals(List.of(), stale, "hint keys for ids that are not registered, or .charged on a tap-only ability");
    }

    @Test
    void hintsAreShortReadableText() {
        for (String key : lang.keySet()) {
            if (!key.startsWith(PREFIX)) continue;
            String text = text(key);
            assertFalse(blank(text), key);
            assertTrue(text.length() <= 48, "too long for the panel (" + text.length() + "): " + text);
            assertEquals(text.strip(), text, key);
            assertFalse(text.contains("avatarbending"), "raw id in hint: " + key);
        }
    }

    /** Fail-first proof of the check: a ghost ability and a charge ability missing its charged key are reported. */
    @Test
    void theMissingHintCheckCatchesGaps() {
        Ability fists = Abilities.FIRE_FISTS;
        assertTrue(fists.usesCharge());
        String tap = PREFIX + fists.translationKey();
        assertEquals(List.of(tap, tap + CHARGED), missingHints(List.of(fists), Map.of()));
        assertEquals(List.of(tap + CHARGED), missingHints(List.of(fists), Map.of(tap, "x")));
        assertEquals(List.of(), missingHints(List.of(fists), Map.of(tap, "x", tap + CHARGED, "y")));
    }
}
