package com.avatarbending.core.earth;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** P-4 kit is lootable, P-5 master scrolls are not, and every looted 3D id has an item model. */
class EarthLootPoolsTest {
    private static final Path RES = Paths.get("src", "main", "resources");

    private static Set<String> lootedNames() throws IOException {
        Set<String> names = new HashSet<>();
        try (DirectoryStream<Path> dir = Files.newDirectoryStream(RES.resolve("data/avatarbending/loot_tables/chests"), "earth_*.json")) {
            for (Path p : dir) {
                JsonObject table = JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
                for (JsonElement pool : table.getAsJsonArray("pools")) {
                    for (JsonElement e : pool.getAsJsonObject().getAsJsonArray("entries")) {
                        JsonObject entry = e.getAsJsonObject();
                        if (entry.has("name")) names.add(entry.get("name").getAsString());
                    }
                }
            }
        }
        return names;
    }

    @Test
    void daiLiKitAndTheBeltAreLootableUntilTheirNpcsExist() throws IOException {
        Set<String> names = lootedNames();
        for (String id : new String[]{"rock_gloves", "rock_shoes", "surveyors_chains", "earth_rumble_belt",
                "meteorite_bracelet", "coin_purse", "large_earth_coin", "war_hammer"}) {
            assertTrue(names.contains("avatarbending:" + id), id + " must be lootable (P-4)");
        }
    }

    @Test
    void masterScrollsAreNeverLooted() throws IOException {
        for (String name : lootedNames()) {
            assertFalse(name.matches("avatarbending:scroll_(seismic_sense|metalbending|earth_armor)"),
                    name + " is taught by the master only (P-5)");
        }
    }

    @Test
    void everyLootedEarthItemHasAnItemModel() throws IOException {
        for (String name : lootedNames()) {
            if (!name.startsWith("avatarbending:")) continue;
            Path model = RES.resolve("assets/avatarbending/models/item/" + name.substring("avatarbending:".length()) + ".json");
            assertTrue(Files.isRegularFile(model), name + " has no item model (typo or unregistered item?)");
        }
    }
}
