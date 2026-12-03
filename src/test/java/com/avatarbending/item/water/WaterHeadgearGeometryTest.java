package com.avatarbending.item.water;

import com.avatarbending.item.SculptedArmor;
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

/** water_gear.json (generated with its textures): the Southern face paint and the Foggy Swamp leaf brim. */
class WaterHeadgearGeometryTest {
    private static final Map<String, String> STYLES = Map.of(
            "southern_face_paint", "southern_warrior",
            "leaf_brim_hat", "foggy_swamp");

    private static JsonObject style(String name) throws Exception {
        try (InputStream in = WaterHeadgearGeometryTest.class.getResourceAsStream("/assets/avatarbending/headgear/water_gear.json")) {
            assertNotNull(in, "water_gear.json");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            assertTrue(root.getAsJsonObject("styles").has(name), "style " + name);
            return root.getAsJsonObject("styles").getAsJsonObject(name);
        }
    }

    private static BufferedImage texture(String style) throws Exception {
        String path = SculptedArmor.headgearTexture(style, "avatarbending:" + STYLES.get(style))
                .replace("avatarbending:", "/assets/avatarbending/");
        try (InputStream in = WaterHeadgearGeometryTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "texture " + path);
            return ImageIO.read(in);
        }
    }

    @Test
    void everyStyleHasBoxesAndAFittingTexture() throws Exception {
        for (String name : STYLES.keySet()) {
            JsonObject st = style(name);
            int tw = st.getAsJsonArray("texture_size").get(0).getAsInt();
            int th = st.getAsJsonArray("texture_size").get(1).getAsInt();
            BufferedImage img = texture(name);
            assertEquals(tw, img.getWidth(), name);
            assertEquals(th, img.getHeight(), name);
            JsonArray boxes = st.getAsJsonArray("boxes");
            assertTrue(boxes.size() > 0 && boxes.size() <= 20, name + " box count " + boxes.size());
            for (JsonElement el : boxes) {
                JsonObject b = el.getAsJsonObject();
                int u = b.getAsJsonArray("uv").get(0).getAsInt();
                int v = b.getAsJsonArray("uv").get(1).getAsInt();
                int w = (int) b.getAsJsonArray("size").get(0).getAsFloat();
                int h = (int) b.getAsJsonArray("size").get(1).getAsFloat();
                int d = (int) b.getAsJsonArray("size").get(2).getAsFloat();
                assertTrue(u + 2 * d + 2 * w <= tw && v + d + h <= th, name + "/" + b.get("name").getAsString() + " UV outside texture");
            }
        }
    }

    @Test
    void facePaintLiesOnTheFaceWithNoSpikesOrEars() throws Exception {
        JsonObject st = style("southern_face_paint");
        JsonArray boxes = st.getAsJsonArray("boxes");
        assertEquals(1, boxes.size(), "one shell over the face, nothing sticking out");
        JsonObject b = boxes.get(0).getAsJsonObject();
        assertTrue(b.get("inflate").getAsFloat() <= 0.3f, "paint hugs the face");
        assertEquals(-8f, b.getAsJsonArray("origin").get(1).getAsFloat(), "nothing rises above the head");
        BufferedImage img = texture("southern_face_paint");
        int u = b.getAsJsonArray("uv").get(0).getAsInt();
        int v = b.getAsJsonArray("uv").get(1).getAsInt();
        int fx = u + 8, fy = v + 8;   // the front face
        for (int x : new int[] {2, 5})
            assertEquals(0, img.getRGB(fx + x, fy + 4) >>> 24, "eye clear at " + x);
        for (int x : new int[] {1, 2, 5, 6}) {
            int rgb = img.getRGB(fx + x, fy + 3);
            assertTrue(rgb >>> 24 != 0 && ((rgb >> 8) & 0xFF) < 70, "eye patch at " + x);
        }
        for (int x : new int[] {3, 4})
            assertEquals(0, img.getRGB(fx + x, fy + 3) >>> 24, "two separate patches: clear between them above the bridge " + x);
        for (int y = 0; y < 8; y++) {
            assertEquals(0, img.getRGB(u + 0 + (y % 8), v + 8 + y) >>> 24, "side face clear (no edge lines)");
            assertEquals(0, img.getRGB(u + 16 + (y % 8), v + 8 + y) >>> 24, "side face clear (no edge lines)");
        }
        for (int x : new int[] {3, 4}) {
            int rgb = img.getRGB(fx + x, fy + 4);
            assertTrue(rgb >>> 24 != 0 && ((rgb >> 8) & 0xFF) < 70, "black nose bridge at " + x);
        }
        for (int[] p : new int[][] {{1, 5}, {6, 5}, {1, 6}, {6, 6}}) {
            int rgb = img.getRGB(fx + p[0], fy + p[1]);
            assertTrue(rgb >>> 24 != 0 && ((rgb >> 8) & 0xFF) < 70, "black cheek stripe at " + p[0] + "," + p[1]);
        }
        for (int x = 2; x < 6; x++) {
            int rgb = img.getRGB(fx + x, fy + 6);
            assertTrue((rgb & 0xFF) > 200 && ((rgb >> 8) & 0xFF) > 200, "white lower face at " + x);
        }
        for (int x = 0; x < 8; x++)
            assertEquals(0, img.getRGB(fx + x, fy + 0) >>> 24, "skin shows at the top of the forehead at " + x);
        for (int x : new int[] {3, 4}) {
            int rgb = img.getRGB(fx + x, fy + 1);
            assertTrue(rgb >>> 24 != 0 && ((rgb >> 8) & 0xFF) < 70, "small black V at the forehead centre " + x);
            assertEquals(0, img.getRGB(fx + x, fy + 2) >>> 24, "forehead below the V is skin " + x);
        }
    }

    @Test
    void leafBrimIsAWideFlatDiscWithALowCrown() throws Exception {
        float minX = 0, maxX = 0, brimTop = 99, brimBottom = -99, crownTop = 99;
        int brims = 0;
        for (JsonElement el : style("leaf_brim_hat").getAsJsonArray("boxes")) {
            JsonObject b = el.getAsJsonObject();
            String n = b.get("name").getAsString();
            float x0 = b.getAsJsonArray("origin").get(0).getAsFloat();
            float y0 = b.getAsJsonArray("origin").get(1).getAsFloat();
            float w = b.getAsJsonArray("size").get(0).getAsFloat();
            float h = b.getAsJsonArray("size").get(1).getAsFloat();
            if (n.startsWith("brim")) {
                brims++;
                assertTrue(h <= 2f, "brim is thin: " + n);
                minX = Math.min(minX, x0);
                maxX = Math.max(maxX, x0 + w);
                brimTop = Math.min(brimTop, y0);
                brimBottom = Math.max(brimBottom, y0 + h);
            } else {
                crownTop = Math.min(crownTop, y0);
            }
        }
        assertTrue(brims >= 5, "a rounded disc is several strips");
        assertTrue(maxX - minX >= 16f, "brim is much wider than the 8 px head: " + (maxX - minX));
        assertTrue(brimBottom - brimTop <= 2f, "brim is flat");
        assertTrue(crownTop > brimTop - 4f, "crown is small and low");
    }
}
