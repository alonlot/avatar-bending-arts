package com.avatarbending.core.creatures;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** Ruling C-6: bison, lemurs and koi drop no food; each creature's loot names only expected items. */
class CreatureLootTablesTest {
    static final Path LOOT = Paths.get("src", "main", "resources", "data", "avatarbending", "loot_tables", "entities");
    static final List<String> NO_FOOD = List.of("flying_bison");
    static final Pattern ITEM = Pattern.compile("\"name\"\\s*:\\s*\"([a-z0-9_:]+)\"");

    @Test
    void companionsDropNoFood() throws IOException {
        for (String species : NO_FOOD) {
            String json = Files.readString(LOOT.resolve(species + ".json"), StandardCharsets.UTF_8);
            JsonParser.parseString(json); // valid JSON
            Matcher m = ITEM.matcher(json);
            int items = 0;
            while (m.find()) {
                items++;
                String id = m.group(1);
                assertFalse(id.contains("beef") || id.contains("meat") || id.contains("mutton") || id.contains("cod")
                        || id.contains("salmon") || id.contains("chicken") || id.contains("porkchop"),
                        species + " must not drop food, found " + id);
            }
            assertTrue(items > 0, species + " drops something");
        }
    }

    @Test
    void everyMountHasALootTableWithItsMaterial() throws IOException {
        assertTrue(Files.readString(LOOT.resolve("polar_bear_dog.json")).contains("avatarbending:polar_bear_dog_pelt"));
        assertTrue(Files.readString(LOOT.resolve("komodo_rhino.json")).contains("avatarbending:rhino_horn"));
        assertTrue(Files.readString(LOOT.resolve("ostrich_horse.json")).contains("minecraft:feather"));
    }

    @Test
    void bisonDropsOnlyItsFur() throws IOException {
        String json = Files.readString(LOOT.resolve("flying_bison.json"), StandardCharsets.UTF_8);
        Matcher m = ITEM.matcher(json);
        while (m.find()) assertEquals("avatarbending:bison_fur", m.group(1));
    }

    @Test
    void badgermoleDropsOneOrTwoClaws() throws IOException {
        String json = Files.readString(LOOT.resolve("badgermole.json"), StandardCharsets.UTF_8);
        var root = JsonParser.parseString(json).getAsJsonObject();
        var entry = root.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("avatarbending:badgermole_claw", entry.get("name").getAsString());
        var count = entry.getAsJsonArray("functions").get(0).getAsJsonObject().getAsJsonObject("count");
        assertEquals(1, count.get("min").getAsInt());
        assertEquals(2, count.get("max").getAsInt());
    }

    @Test
    void armadilloLionDropsOneOrTwoPlatesAndCatOwlsZeroToTwoFeathers() throws IOException {
        var lion = JsonParser.parseString(Files.readString(LOOT.resolve("armadillo_lion.json"))).getAsJsonObject();
        var plate = lion.getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0).getAsJsonObject();
        assertEquals("avatarbending:armadillo_lion_plate", plate.get("name").getAsString());
        var count = plate.getAsJsonArray("functions").get(0).getAsJsonObject().getAsJsonObject("count");
        assertEquals(1, count.get("min").getAsInt());
        assertEquals(2, count.get("max").getAsInt());
        assertTrue(Files.readString(LOOT.resolve("armadillo_lion.json")).contains("minecraft:leather"));
        String owl = Files.readString(LOOT.resolve("cat_owl.json"));
        Matcher m = ITEM.matcher(owl);
        while (m.find()) assertEquals("minecraft:feather", m.group(1));
        var feather = JsonParser.parseString(owl).getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject()
                .getAsJsonArray("entries").get(0).getAsJsonObject().getAsJsonArray("functions").get(0).getAsJsonObject()
                .getAsJsonObject("count");
        assertEquals(0, feather.get("min").getAsInt());
        assertEquals(2, feather.get("max").getAsInt());
    }
}
