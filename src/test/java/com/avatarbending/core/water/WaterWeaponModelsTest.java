package com.avatarbending.core.water;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Plan 2B Task 4 models (water spec 4, 5): the wolf shield is a real 3D hexagon with a spear notch
 * cut into BOTH sides at mid-height and a blocking pose; the bone spear is a long 3D spear in hand
 * with its flat icon in the GUI. Guards the generated JSON against a regression to a flat icon or a
 * notch-less plate.
 */
class WaterWeaponModelsTest {
    static final Path MODELS = Paths.get("src", "main", "resources", "assets", "avatarbending", "models", "item");
    static final Path TEXTURES = Paths.get("src", "main", "resources", "assets", "avatarbending", "textures", "item");

    static JsonObject model(String name) throws IOException {
        return JsonParser.parseString(Files.readString(MODELS.resolve(name + ".json"), StandardCharsets.UTF_8))
                .getAsJsonObject();
    }

    static float f(JsonArray a, int i) { return a.get(i).getAsFloat(); }

    /** Plate x extent [min, max] at model height y (elements on the plate layer z 1..2). */
    static float[] plateExtent(JsonObject shield, float y) {
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (JsonElement e : shield.getAsJsonArray("elements")) {
            JsonArray from = e.getAsJsonObject().getAsJsonArray("from"), to = e.getAsJsonObject().getAsJsonArray("to");
            if (f(from, 2) != 1f || f(to, 2) != 2f) continue;
            if (f(from, 1) <= y && y < f(to, 1)) {
                lo = Math.min(lo, f(from, 0));
                hi = Math.max(hi, f(to, 0));
            }
        }
        return new float[]{lo, hi};
    }

    @Test
    void theWolfShieldIsAHexagonWithANotchOnEachSide() throws IOException {
        JsonObject shield = model("wolf_shield");
        float[] mid = plateExtent(shield, 0f), above = plateExtent(shield, 3f), below = plateExtent(shield, -3f);
        float[] tip = plateExtent(shield, 10.75f);
        assertEquals(-6f, above[0]);
        assertEquals(6f, above[1]);
        assertEquals(-6f, below[0]);
        assertEquals(6f, below[1]);
        assertTrue(mid[0] >= above[0] + 1.5f && mid[1] <= above[1] - 1.5f,
                "a notch at least 1.5 px deep must be cut into both sides at mid-height");
        assertTrue(tip[1] - tip[0] <= 3f, "the plate narrows to a hexagon point at the top");
        boolean handle = false;
        for (JsonElement e : shield.getAsJsonArray("elements")) {
            JsonArray from = e.getAsJsonObject().getAsJsonArray("from");
            if (f(from, 2) < 0f) handle = true;
        }
        assertTrue(handle, "a grip behind the plate, where the vanilla shield's handle is");
        JsonObject override = shield.getAsJsonArray("overrides").get(0).getAsJsonObject();
        assertEquals(1f, override.getAsJsonObject("predicate").get("minecraft:blocking").getAsFloat());
        assertEquals("avatarbending:item/wolf_shield_blocking", override.get("model").getAsString());
        assertEquals("avatarbending:item/wolf_shield", model("wolf_shield_blocking").get("parent").getAsString());
        assertTrue(model("wolf_shield_blocking").getAsJsonObject("display").has("firstperson_lefthand"));
    }

    @Test
    void theShieldAtlasIsPaintedBlueWithABoneRim() throws IOException {
        BufferedImage im = ImageIO.read(TEXTURES.resolve("wolf_shield_model.png").toFile());
        assertEquals(64, im.getWidth());
        int rim = im.getRGB(0, 16);                    // left edge of the front face, above the notch
        int field = im.getRGB(12, 28);                 // centre of the front face, below the head
        assertTrue(((rim >> 16) & 0xff) > 150 && ((rim >> 8) & 0xff) > 140, "bone-white rim");
        assertTrue((field & 0xff) > ((field >> 16) & 0xff) + 60, "blue painted field");
    }

    @Test
    void theSpearIsThreeDimensionalInHandAndAnIconInTheInventory() throws IOException {
        JsonObject spear = model("bone_spear");
        assertEquals("forge:separate_transforms", spear.get("loader").getAsString());
        assertEquals("avatarbending:item/bone_spear_in_hand",
                spear.getAsJsonObject("base").get("parent").getAsString());
        assertEquals("avatarbending:item/bone_spear", spear.getAsJsonObject("perspectives").getAsJsonObject("gui")
                .getAsJsonObject("textures").get("layer0").getAsString());
        float lo = Float.MAX_VALUE, hi = -Float.MAX_VALUE;
        for (JsonElement e : model("bone_spear_in_hand").getAsJsonArray("elements")) {
            lo = Math.min(lo, f(e.getAsJsonObject().getAsJsonArray("from"), 1));
            hi = Math.max(hi, f(e.getAsJsonObject().getAsJsonArray("to"), 1));
        }
        assertTrue(hi - lo >= 32f, "a spear longer than two blocks of item pixels, got " + (hi - lo));
    }
}
