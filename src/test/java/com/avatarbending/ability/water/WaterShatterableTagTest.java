package com.avatarbending.ability.water;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Fix batch I4: an ice construct shatters only an allow-list of brittle blocks (glass, panes,
 * leaves, ice) - never dirt, sand or anything else that merely has a low hardness.
 */
class WaterShatterableTagTest {
    private static Set<String> entries() throws IOException {
        try (InputStream in = WaterShatterableTagTest.class.getResourceAsStream(
                "/data/avatarbending/tags/blocks/water_shatterable.json")) {
            assertNotNull(in, "missing data/avatarbending/tags/blocks/water_shatterable.json");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertFalse(root.get("replace").getAsBoolean(), "the tag must not replace other packs' entries");
            Set<String> out = new HashSet<>();
            JsonArray values = root.getAsJsonArray("values");
            for (JsonElement e : values) {
                out.add(e.isJsonObject() ? e.getAsJsonObject().get("id").getAsString() : e.getAsString());
            }
            return out;
        }
    }

    @Test
    void theAllowListHoldsGlassPanesLeavesAndIce() throws IOException {
        Set<String> tag = entries();
        for (String required : new String[]{"#forge:glass", "#forge:glass_panes", "#minecraft:leaves",
                "minecraft:ice", "minecraft:frosted_ice"}) {
            assertTrue(tag.contains(required), "water_shatterable must contain " + required + ", has " + tag);
        }
    }

    @Test
    void softGroundAndHardIceAreNotOnIt() throws IOException {
        Set<String> tag = entries();
        for (String forbidden : new String[]{"minecraft:dirt", "minecraft:sand", "minecraft:gravel",
                "minecraft:grass_block", "minecraft:packed_ice", "minecraft:blue_ice", "#minecraft:dirt",
                "#minecraft:sand", "#minecraft:ice"}) {
            assertFalse(tag.contains(forbidden), forbidden + " must not shatter");
        }
    }
}
