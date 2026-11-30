package com.avatarbending.primitive;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Plan 4B Task 3: the pure parts of AirWorldEdit (caps, griefing policy) and the air_cuttable whitelist. */
class AirWorldEditTest {
    private static final Path TAG = Path.of("src/main/resources/data/avatarbending/tags/blocks/air_cuttable.json");

    @Test
    void aCastBudgetIsCappedAtTheHardLimit() {
        assertEquals(4, AirWorldEdit.budget(4).remaining());
        assertEquals(AirWorldEdit.MAX_EDITS_PER_CAST, AirWorldEdit.budget(100_000).remaining(),
                "no ability may ask for more than the per-cast cap");
        assertEquals(0, AirWorldEdit.budget(-3).remaining());
    }

    @Test
    void onlyPuttingOutFireIgnoresMobGriefing() {
        // mobGriefing=false stops every edit that takes something away from the world; dousing a fire
        // protects the world, so it stays allowed (a bender may always put out a fire).
        assertFalse(AirWorldEdit.Edit.EXTINGUISH.needsGriefing());
        for (AirWorldEdit.Edit e : AirWorldEdit.Edit.values()) {
            if (e != AirWorldEdit.Edit.EXTINGUISH) assertTrue(e.needsGriefing(), e + " must respect mobGriefing");
        }
        assertTrue(AirWorldEdit.permitted(AirWorldEdit.Edit.EXTINGUISH, false));
        assertFalse(AirWorldEdit.permitted(AirWorldEdit.Edit.CUT, false));
        assertTrue(AirWorldEdit.permitted(AirWorldEdit.Edit.CUT, true));
    }

    @Test
    void theCuttableWhitelistIsTimberPlantsAndSoftStoneOnly() throws IOException {
        JsonObject root = JsonParser.parseString(Files.readString(TAG)).getAsJsonObject();
        assertFalse(root.get("replace").getAsBoolean(), "datapacks extend the list, never replace it");
        JsonArray values = root.getAsJsonArray("values");
        Set<String> ids = new HashSet<>();
        for (JsonElement v : values) ids.add(v.getAsString());
        assertTrue(ids.contains("#minecraft:logs") && ids.contains("#minecraft:planks"), "spec: cuts timber");
        assertTrue(ids.contains("minecraft:stone") && ids.contains("minecraft:cobblestone"), "spec: cuts stone");
        assertTrue(ids.contains("#minecraft:leaves"), "leaves");
        for (String forbidden : Set.of("minecraft:obsidian", "minecraft:iron_block", "minecraft:bedrock",
                "minecraft:chest", "minecraft:deepslate", "#minecraft:crops", "minecraft:netherite_block")) {
            assertFalse(ids.contains(forbidden), forbidden + " is never air-cuttable");
        }
    }
}
