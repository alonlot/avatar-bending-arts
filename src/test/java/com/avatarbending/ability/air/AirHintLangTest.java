package com.avatarbending.ability.air;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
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
 * The air half of {@code HintLangTest} (drift E3): every registered AIR ability has its wheel name,
 * a description that says more than the name, a key-hint line ({@code hint.avatarbending.<path>},
 * at most 48 characters) and, exactly for the charged ids, a {@code .charged} hint. The overlay shows
 * nothing for a missing key, so a forgotten hint would leave a silent blank line.
 */
class AirHintLangTest {
    private static final String HINT = "hint.avatarbending.";
    private static final String NAME = "ability.avatarbending.";
    private static final String CHARGED = ".charged";
    private static final int MAX_HINT = 48;
    private static final Path LANG = Paths.get("src", "main", "resources", "assets", "avatarbending",
            "lang", "en_us.json");

    private static Map<String, String> lang;

    @BeforeAll
    static void load() throws IOException {
        JsonObject json = JsonParser.parseString(Files.readString(LANG, StandardCharsets.UTF_8)).getAsJsonObject();
        lang = new HashMap<>();
        json.entrySet().forEach(e -> lang.put(e.getKey(), e.getValue().getAsString()));
        Abilities.bootstrap();
    }

    /** Missing or malformed keys of {@code abilities}. Pure so the proof below can feed it. */
    static List<String> problems(Iterable<Ability> abilities, Map<String, String> text) {
        List<String> out = new ArrayList<>();
        for (Ability a : abilities) {
            String path = a.translationKey();
            String name = text.get(NAME + path);
            String desc = text.get(NAME + path + ".desc");
            String hint = text.get(HINT + path);
            String charged = text.get(HINT + path + CHARGED);
            if (blank(name)) out.add(NAME + path);
            if (blank(desc) || (name != null && desc.length() <= name.length())) out.add(NAME + path + ".desc");
            if (blank(hint) || hint.length() > MAX_HINT) out.add(HINT + path);
            if (a.usesCharge() && (blank(charged) || charged.length() > MAX_HINT)) out.add(HINT + path + CHARGED);
            if (!a.usesCharge() && charged != null) out.add(HINT + path + CHARGED + " (tap-only)");
        }
        return out;
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    @Test
    void everyAirAbilityHasNameDescriptionHintAndChargedHint() {
        List<Ability> air = Abilities.REGISTRY.forElement(Element.AIR);
        assertFalse(air.isEmpty(), "positive control: air families are registered");
        assertEquals(List.of(), problems(air, lang));
    }

    @Test
    void variantNamesKeepTheFamilyColonVariantForm() {
        for (Ability a : Abilities.REGISTRY.forElement(Element.AIR)) {
            if (a.family().equals(a.id())) continue;
            String root = lang.get(NAME + Abilities.REGISTRY.get(a.family()).orElseThrow().translationKey());
            String name = lang.get(NAME + a.translationKey());
            assertTrue(name != null && name.startsWith(root + ": "), a.id() + " is named \"" + root + ": ...\": " + name);
        }
    }

    @Test
    void theLangNamesMatchTheTuningTable() {
        for (Ability a : Abilities.REGISTRY.forElement(Element.AIR)) {
            assertEquals(AirTuning.of(a.id()).name(), lang.get(NAME + a.translationKey()), a.id());
        }
    }

    /** Fail-first proof of the check itself. */
    @Test
    void theCheckCatchesEveryGap() {
        Ability blast = Abilities.REGISTRY.get(AirBlast.ID).orElseThrow();
        assertTrue(blast.usesCharge());
        String n = NAME + "air_blast";
        String h = HINT + "air_blast";
        assertEquals(List.of(n, n + ".desc", h, h + CHARGED), problems(List.of(blast), Map.of()));
        Map<String, String> full = Map.of(n, "Air Blast", n + ".desc", "A longer sentence.", h, "x", h + CHARGED, "y");
        assertEquals(List.of(), problems(List.of(blast), full));
        Map<String, String> shortDesc = new HashMap<>(full);
        shortDesc.put(n + ".desc", "Air");
        assertEquals(List.of(n + ".desc"), problems(List.of(blast), shortDesc));
        Map<String, String> longHint = new HashMap<>(full);
        longHint.put(h, "x".repeat(MAX_HINT + 1));
        assertEquals(List.of(h), problems(List.of(blast), longHint));
    }
}
