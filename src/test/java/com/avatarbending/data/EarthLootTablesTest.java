package com.avatarbending.data;

import com.avatarbending.core.earth.EarthScrollFamilies;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Scroll loot follows the tier rules (earth spec 3; master spec 8; P-5): town chests carry exactly
 * the Novice scrolls, Omashu and Earth Rumble chests exactly the Adept scrolls, and no earth chest
 * ever carries a Master scroll. Also: every scroll has a model, a texture and a name. Reads the
 * shipped JSON as text (the test's working directory is the project root). Other plans may add
 * non-scroll entries to these tables (Plan 3D's Dai Li items); only scroll entries are checked.
 */
class EarthLootTablesTest {
    private static final Path RES = Paths.get("src", "main", "resources");
    private static final Path CHESTS = RES.resolve(Paths.get("data", "avatarbending", "loot_tables", "chests"));
    private static final Pattern SCROLL = Pattern.compile("\"avatarbending:scroll_([a-z_]+)\"");

    private static Set<String> scrollsIn(String table) throws IOException {
        String json = Files.readString(CHESTS.resolve(table + ".json"), StandardCharsets.UTF_8);
        Set<String> found = new HashSet<>();
        Matcher m = SCROLL.matcher(json);
        while (m.find()) found.add(m.group(1));
        return found;
    }

    @Test
    void townChestsCarryExactlyTheNoviceScrolls() throws IOException {
        assertEquals(new HashSet<>(EarthScrollFamilies.NOVICE), scrollsIn("earth_town_novice"));
    }

    @Test
    void omashuAndEarthRumbleCarryExactlyTheAdeptScrolls() throws IOException {
        assertEquals(new HashSet<>(EarthScrollFamilies.ADEPT), scrollsIn("earth_omashu_adept"));
        assertEquals(new HashSet<>(EarthScrollFamilies.ADEPT), scrollsIn("earth_rumble_adept"));
    }

    @Test
    void noEarthChestEverCarriesAMasterScroll() throws IOException {
        List<Path> tables;
        try (Stream<Path> s = Files.list(CHESTS)) {
            tables = s.filter(p -> p.getFileName().toString().startsWith("earth_")).toList();
        }
        assertTrue(tables.size() >= 3, "expected the three earth chest tables, found " + tables);
        for (Path p : tables) {
            String table = p.getFileName().toString().replace(".json", "");
            for (String master : EarthScrollFamilies.MASTER) {
                assertTrue(!scrollsIn(table).contains(master),
                        table + " must not loot the Master scroll " + master + " (P-5)");
            }
        }
    }

    @Test
    void everyScrollHasAModelATextureAndAName() throws IOException {
        String lang = Files.readString(RES.resolve(Paths.get("assets", "avatarbending", "lang", "en_us.json")),
                StandardCharsets.UTF_8);
        for (String family : EarthScrollFamilies.all()) {
            String item = EarthScrollFamilies.itemPath(family);
            assertTrue(Files.exists(RES.resolve(Paths.get("assets", "avatarbending", "models", "item", item + ".json"))),
                    "missing model for " + item);
            assertTrue(Files.exists(RES.resolve(Paths.get("assets", "avatarbending", "textures", "item", item + ".png"))),
                    "missing texture for " + item);
            assertTrue(lang.contains("\"item.avatarbending." + item + "\""), "missing lang for " + item);
        }
    }
}
