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

    private static JsonObject imperial() throws Exception {
        try (InputStream in = FireHeadgearGeometryTest.class.getResourceAsStream("/assets/avatarbending/headgear/fire_headgear.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("styles").getAsJsonObject("imperial_helmet");
        }
    }

    @Test
    void imperialHelmetHasExactlyThreeSpikes() throws Exception {
        int spikes = 0;
        for (JsonElement el : imperial().getAsJsonArray("boxes")) {
            JsonObject b = el.getAsJsonObject();
            float top = b.getAsJsonArray("origin").get(1).getAsFloat() - b.get("inflate").getAsFloat();
            if (b.get("name").getAsString().startsWith("spike")) {
                spikes++;
                assertTrue(top < -13f, "spike rises above the dome: " + b.get("name"));
            } else {
                assertTrue(top > -9f, "only spikes may rise above the dome, got " + b.get("name") + " at " + top);
            }
        }
        assertEquals(3, spikes, "three spike elements");
    }

    @Test
    void imperialFaceplateHasThreeSeeThroughEyeHoles() throws Exception {
        JsonObject mask = null;
        for (JsonElement el : imperial().getAsJsonArray("boxes")) {
            if (el.getAsJsonObject().get("name").getAsString().equals("mask")) mask = el.getAsJsonObject();
        }
        assertNotNull(mask, "mask box");
        int u = mask.getAsJsonArray("uv").get(0).getAsInt();
        int v = mask.getAsJsonArray("uv").get(1).getAsInt();
        int w = (int) mask.getAsJsonArray("size").get(0).getAsFloat();
        int h = (int) mask.getAsJsonArray("size").get(1).getAsFloat();
        int d = (int) mask.getAsJsonArray("size").get(2).getAsFloat();
        BufferedImage img;
        try (InputStream in = getClass().getResourceAsStream(
                "/assets/avatarbending/textures/models/armor/headgear/imperial_helmet_imperial_firebender.png")) {
            img = ImageIO.read(in);
        }
        int fx = u + d, fy = v + d;
        int holes = 0;
        for (int y = 0; y < h; y++) {
            int run = 0;
            for (int x = 0; x <= w; x++) {
                boolean clear = x < w && (img.getRGB(fx + x, fy + y) >>> 24) == 0;
                if (clear) {
                    run++;
                } else {
                    if (run > 0) {
                        assertTrue(run >= 2, "eye hole at least 2 px wide");
                        if (y == 2) holes++;
                    }
                    run = 0;
                }
            }
        }
        assertEquals(3, holes, "three eye holes in a row");
        assertEquals(255, img.getRGB(fx + 3, fy + 2) >>> 24, "metal between the holes");
        assertEquals(255, img.getRGB(fx + 6, fy + 3) >>> 24, "metal between the holes");
        assertEquals(0, img.getRGB(fx + 4, fy + 2) >>> 24, "2x2 centre hole");
        assertEquals(0, img.getRGB(fx + 5, fy + 3) >>> 24, "2x2 centre hole");
    }
}
