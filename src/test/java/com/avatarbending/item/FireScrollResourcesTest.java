package com.avatarbending.item;

import com.avatarbending.ability.Abilities;
import com.avatarbending.ability.Ability;
import com.avatarbending.ability.AbilityVariant;
import com.avatarbending.core.Element;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Plan 1E Task 8: data-side checks for the 13 fire scrolls. Reads src/main/resources directly
 * (GameTest servers only load data packs, so they cannot see assets/). Master scrolls are
 * registered but must be in NO loot table (Fire spec section 2: master NPC only; master spec 8.5).
 */
class FireScrollResourcesTest {
    private static final Path RES = Paths.get("src", "main", "resources");
    private static final Path ASSETS = RES.resolve("assets/avatarbending");
    private static final Path DATA = RES.resolve("data/avatarbending");

    /** name -> tier, in Fire spec order. */
    private static final Map<String, String> SCROLLS = new LinkedHashMap<>();
    static {
        for (String n : new String[]{"fire_fists", "fire_stream", "fireball_barrage", "flame_knives", "blazing_ring"})
            SCROLLS.put(n, "novice");
        for (String n : new String[]{"fire_whip", "fire_blade", "flame_shield", "leg_forms", "flame_charge"})
            SCROLLS.put(n, "adept");
        for (String n : new String[]{"fire_breathing", "jet_propulsion", "lightning", "combustion"})
            SCROLLS.put(n, "master");
    }

    private static JsonObject json(Path p) throws IOException {
        try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        }
    }

    @Test
    void fourteenScrollsAreDeclared() {
        assertEquals(14, SCROLLS.size()); // 13 canon scrolls plus combustion
    }

    /**
     * Since the Plan 1D merge every fire ability exists: each scroll's ability id must resolve in the
     * REAL registry to a fire family root, and the tier this test (and the loot tables) assume for
     * the scroll must be that ability's real required tier. A drift in either Plan's tiers would put
     * a scroll in the wrong chest (or a Master scroll in a chest), so this fails loudly.
     */
    @Test
    void everyScrollTeachesARegisteredFireFamilyRootOfTheSameTier() {
        Abilities.bootstrap();
        List<String> mismatches = new ArrayList<>();
        for (Map.Entry<String, String> e : SCROLLS.entrySet()) {
            String id = "avatarbending:" + e.getKey();
            Optional<Ability> found = Abilities.REGISTRY.get(id);
            if (found.isEmpty()) { mismatches.add(id + " is not registered"); continue; }
            Ability a = found.get();
            if (a.element() != Element.FIRE) mismatches.add(id + " is " + a.element() + ", not FIRE");
            if (a.variant() != AbilityVariant.PRIMARY || !a.family().equals(id))
                mismatches.add(id + " is not a family root (family " + a.family() + ")");
            String realTier = a.requiredTier().name().toLowerCase(Locale.ROOT);
            if (!realTier.equals(e.getValue()))
                mismatches.add("scroll_" + e.getKey() + " is filed as " + e.getValue() + " but the ability is " + realTier);
        }
        assertTrue(mismatches.isEmpty(), "scroll/registry mismatches: " + mismatches);
    }

    /** Every fire family root has a scroll (no ability that can only be learned by cheating). */
    @Test
    void everyFireFamilyRootHasAScroll() {
        Abilities.bootstrap();
        Set<String> roots = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.familyRoots(Element.FIRE)) roots.add(a.id());
        Set<String> scrolled = new TreeSet<>();
        for (String n : SCROLLS.keySet()) scrolled.add("avatarbending:" + n);
        assertEquals(roots, scrolled, "fire family roots vs scrolls");
    }

    /** Master-tier abilities, read from the REAL registry (not from the hand-written table above). */
    private static Set<String> scrollIdsOfRealMasterAbilities() {
        Abilities.bootstrap();
        Set<String> out = new TreeSet<>();
        for (Ability a : Abilities.REGISTRY.familyRoots(Element.FIRE)) {
            if (a.requiredTier() == com.avatarbending.core.MasteryTier.MASTER) {
                out.add("avatarbending:scroll_" + a.id().substring(a.id().indexOf(':') + 1));
            }
        }
        assertFalse(out.isEmpty(), "positive control: the registry must hold Master fire abilities");
        return out;
    }

    @Test
    void noScrollOfARealMasterTierAbilityIsInAnyLootTable() throws IOException {
        Set<String> master = scrollIdsOfRealMasterAbilities();
        List<String> offenders = new ArrayList<>();
        for (Path table : allLootTables()) {
            String text = Files.readString(table, StandardCharsets.UTF_8);
            for (String id : master) if (text.contains(id)) offenders.add(table + " holds " + id);
        }
        assertTrue(offenders.isEmpty(), "Master-tier ability scrolls must be in no loot table: " + offenders);
    }

    @Test
    void everyScrollHasAGeneratedItemModelPointingAtItsOwnTexture() throws IOException {
        for (String name : SCROLLS.keySet()) {
            Path model = ASSETS.resolve("models/item/scroll_" + name + ".json");
            assertTrue(Files.isRegularFile(model), "missing item model " + model);
            JsonObject o = json(model);
            assertEquals("minecraft:item/generated", o.get("parent").getAsString(), name);
            assertEquals("avatarbending:item/scroll_" + name,
                    o.getAsJsonObject("textures").get("layer0").getAsString(), name);
        }
    }

    @Test
    void everyScrollHasATexture() throws IOException {
        for (String name : SCROLLS.keySet()) {
            Path tex = ASSETS.resolve("textures/item/scroll_" + name + ".png");
            assertTrue(Files.isRegularFile(tex), "missing texture " + tex);
            assertTrue(Files.size(tex) > 50, "texture looks empty: " + tex);
        }
    }

    @Test
    void everyScrollAndItsAbilityHaveLangEntries() throws IOException {
        JsonObject lang = json(ASSETS.resolve("lang/en_us.json"));
        for (String name : SCROLLS.keySet()) {
            for (String key : new String[]{"item.avatarbending.scroll_" + name, "ability.avatarbending." + name}) {
                assertTrue(lang.has(key), "en_us.json lacks " + key);
                assertFalse(lang.get(key).getAsString().isBlank(), "blank lang value for " + key);
            }
        }
    }

    private static List<Path> allLootTables() throws IOException {
        Path root = DATA.resolve("loot_tables");
        assertTrue(Files.isDirectory(root), "data/avatarbending/loot_tables/ (PLURAL) must exist");
        try (Stream<Path> s = Files.walk(root)) {
            return s.filter(p -> p.toString().endsWith(".json")).toList();
        }
    }

    private static Set<String> itemsIn(Path lootTable) throws IOException {
        assertTrue(Files.isRegularFile(lootTable), "missing loot table " + lootTable);
        Set<String> out = new TreeSet<>();
        for (JsonElement pool : json(lootTable).getAsJsonArray("pools")) {
            JsonArray entries = pool.getAsJsonObject().getAsJsonArray("entries");
            for (JsonElement e : entries) {
                JsonObject eo = e.getAsJsonObject();
                if (eo.has("name")) out.add(eo.get("name").getAsString());
            }
        }
        return out;
    }

    /** The scroll entries of a chest; the same chests also hold the Fire Nation equipment pool. */
    private static Set<String> scrollsIn(Path lootTable) throws IOException {
        Set<String> out = new TreeSet<>(itemsIn(lootTable));
        out.removeIf(id -> !id.startsWith("avatarbending:scroll_"));
        return out;
    }

    private static Set<String> idsOfTier(String tier) {
        Set<String> out = new TreeSet<>();
        SCROLLS.forEach((n, t) -> { if (t.equals(tier)) out.add("avatarbending:scroll_" + n); });
        return out;
    }

    @Test
    void noviceTableHoldsExactlyTheFiveNoviceScrolls() throws IOException {
        assertEquals(idsOfTier("novice"),
                scrollsIn(DATA.resolve("loot_tables/chests/caldera_town_novice.json")));
    }

    @Test
    void adeptTableHoldsExactlyTheFiveAdeptScrolls() throws IOException {
        assertEquals(idsOfTier("adept"),
                scrollsIn(DATA.resolve("loot_tables/chests/sun_warrior_adept.json")));
    }

    @Test
    void noMasterScrollIsMentionedByAnyDataFile() throws IOException {
        List<String> offenders = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> s = Files.walk(DATA)) {
            files = s.filter(Files::isRegularFile).filter(f -> f.toString().endsWith(".json")).toList();
        }
        for (Path p : files) {
            String text = Files.readString(p, StandardCharsets.UTF_8);
            for (String id : idsOfTier("master")) {
                if (text.contains(id)) offenders.add(p + " mentions " + id);
            }
        }
        assertTrue(offenders.isEmpty(), "Master scrolls must be in no data file: " + offenders);
        assertFalse(allLootTables().isEmpty());
    }
}
