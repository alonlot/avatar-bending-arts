package com.avatarbending.item.festival;

import com.avatarbending.core.fire.ChiliBuff;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/** Data-side checks for the festival goods, daggers, chili and the Pai Sho set; plus the pure chili maths. */
class FestivalResourcesTest {
    private static final Path RES = Paths.get("src", "main", "resources");
    private static final Path ASSETS = RES.resolve("assets/avatarbending");
    private static final String[] ALL = {"poison_knife", "pearl_handled_dagger", "kabuki_mask", "paper_dragon",
            "fire_flakes", "chili", "pai_sho_tile_set"};
    /** Chili is loot-only. */
    private static final String[] CRAFTED = {"poison_knife", "pearl_handled_dagger", "kabuki_mask", "paper_dragon",
            "fire_flakes", "pai_sho_tile_set"};

    private static JsonObject json(Path p) throws IOException {
        assertTrue(Files.isRegularFile(p), "missing " + p);
        return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyCraftedItemHasARecipeThatYieldsIt() throws IOException {
        for (String id : CRAFTED) {
            JsonObject r = json(RES.resolve("data/avatarbending/recipes/" + id + ".json"));
            assertTrue(r.get("type").getAsString().startsWith("minecraft:crafting_"), id);
            assertEquals("avatarbending:" + id, r.getAsJsonObject("result").get("item").getAsString(), id);
        }
    }

    @Test
    void chiliHasNoRecipe() {
        assertFalse(Files.exists(RES.resolve("data/avatarbending/recipes/chili.json")));
    }

    @Test
    void everyItemHasModelTextureAndLang() throws IOException {
        JsonObject lang = json(ASSETS.resolve("lang/en_us.json"));
        for (String id : ALL) {
            JsonObject m = json(ASSETS.resolve("models/item/" + id + ".json"));
            boolean knife = id.equals("poison_knife") || id.equals("pearl_handled_dagger");
            assertEquals(knife ? "minecraft:item/handheld" : "minecraft:item/generated", m.get("parent").getAsString(), id);
            BufferedImage img = ImageIO.read(ASSETS.resolve("textures/item/" + id + ".png").toFile());
            assertEquals(16, img.getWidth());
            assertEquals(16, img.getHeight());
            assertTrue(lang.has("item.avatarbending." + id), "lang " + id);
        }
        assertEquals("Never give up without a fight", lang.get("item.avatarbending.pearl_handled_dagger.lore").getAsString());
        assertEquals("A full set of Pai Sho tiles", lang.get("item.avatarbending.pai_sho_tile_set.lore").getAsString());
    }

    @Test
    void chiliBuffMathsIsTimedAndSmall() {
        assertTrue(ChiliBuff.isActive(600L, 599L));
        assertFalse(ChiliBuff.isActive(600L, 600L));
        assertEquals(1.25f, ChiliBuff.bonusRegen(2.5f), 1e-6);
        assertTrue(ChiliBuff.INSTANT_CHI > 0 && ChiliBuff.INSTANT_CHI <= 20f);
        assertTrue(ChiliBuff.DURATION_TICKS >= 400 && ChiliBuff.DURATION_TICKS <= 1200);
    }
}
