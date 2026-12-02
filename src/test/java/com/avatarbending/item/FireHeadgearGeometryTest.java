package com.avatarbending.item;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** fire_headgear.json (generated with its textures) is consistent: styles, textures, UV bounds. */
class FireHeadgearGeometryTest {
    /** style -> material path, as FireItems wires them. */
    private static final Map<String, String> STYLES = Map.of(
            "imperial_helmet", "imperial_firebender",
            "fire_lord_crown", "fire_lord_headpiece",
            "crown_prince_crown", "crown_prince_headpiece",
            "fire_sage_headpiece", "fire_sage",
            "fire_army_heavy_helmet", "fire_army_heavy");

    @Test
    void everyFireStyleHasBoxesAndAFittingTexture() throws Exception {
        JsonObject root;
        try (InputStream in = getClass().getResourceAsStream("/assets/avatarbending/headgear/fire_headgear.json")) {
            assertNotNull(in, "fire_headgear.json");
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        JsonObject styles = root.getAsJsonObject("styles");
        for (Map.Entry<String, String> e : STYLES.entrySet()) {
            String style = e.getKey();
            assertTrue(styles.has(style), "style " + style);
            JsonObject st = styles.getAsJsonObject(style);
            int tw = st.getAsJsonArray("texture_size").get(0).getAsInt();
            int th = st.getAsJsonArray("texture_size").get(1).getAsInt();
            String texPath = SculptedArmor.headgearTexture(style, "avatarbending:" + e.getValue())
                    .replace("avatarbending:", "/assets/avatarbending/");
            try (InputStream in = getClass().getResourceAsStream(texPath)) {
                assertNotNull(in, "texture " + texPath);
                BufferedImage img = ImageIO.read(in);
                assertEquals(tw, img.getWidth(), texPath);
                assertEquals(th, img.getHeight(), texPath);
            }
            JsonArray boxes = st.getAsJsonArray("boxes");
            assertTrue(boxes.size() > 0 && boxes.size() <= 20, style + " box count " + boxes.size());
            for (JsonElement el : boxes) {
                JsonObject b = el.getAsJsonObject();
                int u = b.getAsJsonArray("uv").get(0).getAsInt();
                int v = b.getAsJsonArray("uv").get(1).getAsInt();
                int w = (int) b.getAsJsonArray("size").get(0).getAsFloat();
                int h = (int) b.getAsJsonArray("size").get(1).getAsFloat();
                int d = (int) b.getAsJsonArray("size").get(2).getAsFloat();
                assertTrue(u >= 0 && v >= 0 && u + 2 * d + 2 * w <= tw && v + d + h <= th,
                        style + "/" + b.get("name").getAsString() + " UV outside texture");
            }
        }
    }
}
