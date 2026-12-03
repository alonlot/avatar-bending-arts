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

    private static JsonObject box(JsonObject st, String name) {
        for (JsonElement el : st.getAsJsonArray("boxes")) {
            if (el.getAsJsonObject().get("name").getAsString().equals(name)) return el.getAsJsonObject();
        }
        throw new AssertionError("box " + name);
    }

    private static float f(JsonObject b, String key, int i) {
        return b.getAsJsonArray(key).get(i).getAsFloat();
    }

    private static int alpha(BufferedImage img, JsonObject b, int dx, int dy) {
        return img.getRGB(b.getAsJsonArray("uv").get(0).getAsInt() + dx, b.getAsJsonArray("uv").get(1).getAsInt() + dy) >>> 24;
    }

    private static boolean dark(BufferedImage img, JsonObject b, int x, int y) {
        int rgb = img.getRGB(b.getAsJsonArray("uv").get(0).getAsInt() + x, b.getAsJsonArray("uv").get(1).getAsInt() + y);
        return rgb >>> 24 != 0 && ((rgb >> 8) & 0xFF) < 70;
    }

    @Test
    void southernHeadIsSculptedHairWolfTailAndAFrontOnlyPaintPlane() throws Exception {
        JsonObject st = style("southern_face_paint");
        BufferedImage img = texture("southern_face_paint");

        // hair shell: small inflate, top of the head only, forehead covered by its top row alone
        JsonObject cap = box(st, "hair_cap");
        assertTrue(cap.get("inflate").getAsFloat() <= 0.35f, "hair hugs the head");
        assertEquals(3f, f(cap, "size", 1), "hair covers the top 3 px of the sides");
        int cu = 8; // front face of an 8x3x8 box starts at u + depth, v + depth
        for (int x = 0; x < 8; x++) {
            assertTrue(alpha(img, cap, cu + x, 8) != 0, "hairline row at " + x);
            assertEquals(0, alpha(img, cap, cu + x, 9), "forehead below the hairline is skin " + x);
            assertEquals(0, alpha(img, cap, cu + x, 10), "forehead below the hairline is skin " + x);
        }

        // wolf tail: a knot, a tie and rotated tail segments, all above the crown and behind the head's centre
        float top = 0;
        int rotated = 0;
        for (String n : new String[] {"knot", "tie", "tail_a"}) {
            JsonObject b = box(st, n);
            assertTrue(f(b, "origin", 2) >= 0f, n + " sits at the crown-back");
            assertTrue(f(b, "size", 0) <= 2f, n + " is 2 px wide");
            top = Math.min(top, f(b, "origin", 1));
            if (b.has("rotation")) {
                rotated++;
                assertTrue(b.has("pivot"), n + " needs a pivot");
            }
        }
        assertEquals(1, rotated, "one rotated tail");
        assertTrue(top <= -10f && top >= -13.5f, "short tail, at most about 3 px above the head (-8): " + top);

        // war paint: one zero-depth plane in front of the face, nothing on the sides
        JsonObject paint = box(st, "paint");
        assertEquals(0f, f(paint, "size", 2), "paint plane has no depth");
        assertEquals(0f, paint.get("inflate").getAsFloat(), "paint plane is not inflated");
        assertEquals(-4.05f, f(paint, "origin", 2), 1e-4f, "just in front of the face (z = -4)");
        assertEquals(8f, f(paint, "size", 0));
        assertEquals(8f, f(paint, "size", 1));
        for (int y = 0; y < 8; y++) {
            assertEquals(0, alpha(img, paint, 0, y), "outer column 0 stays clear, row " + y);
            assertEquals(0, alpha(img, paint, 7, y), "outer column 7 stays clear, row " + y);
        }
        for (int x = 1; x < 7; x++) assertTrue(dark(img, paint, x, 4), "black eye band at " + x);
        for (int x : new int[] {1, 2, 5, 6}) assertTrue(dark(img, paint, x, 3), "black eye band above the eyes at " + x);
        for (int x : new int[] {3, 4}) assertEquals(0, alpha(img, paint, x, 3), "skin notch above the nose " + x);
        for (int x : new int[] {2, 3, 4, 5}) {
            int rgb = img.getRGB(paint.getAsJsonArray("uv").get(0).getAsInt() + x, paint.getAsJsonArray("uv").get(1).getAsInt() + 1);
            assertTrue(rgb >>> 24 != 0 && (rgb & 0xFF) > 200 && ((rgb >> 8) & 0xFF) > 200, "white forehead V, top row at " + x);
        }
        for (int x : new int[] {3, 4}) {
            int rgb = img.getRGB(paint.getAsJsonArray("uv").get(0).getAsInt() + x, paint.getAsJsonArray("uv").get(1).getAsInt() + 2);
            assertTrue(rgb >>> 24 != 0 && (rgb & 0xFF) > 200, "white forehead V, point at " + x);
        }
        for (int x : new int[] {1, 6}) assertTrue(dark(img, paint, x, 5) && dark(img, paint, x, 6), "cheek stripe at " + x);
        for (int x : new int[] {2, 5}) assertEquals(0, alpha(img, paint, x, 6), "stripe tapers to one pixel " + x);
        for (int y = 5; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                int rgb = img.getRGB(paint.getAsJsonArray("uv").get(0).getAsInt() + x, paint.getAsJsonArray("uv").get(1).getAsInt() + y);
                assertTrue(rgb >>> 24 == 0 || ((rgb >> 8) & 0xFF) < 70, "no white below the eyes " + x + "," + y);
            }
        }
        // the paint plane's other faces (back, and the zero-width sides) carry no pixels beyond the 8x8 front
        for (int y = 0; y < 8; y++) {
            for (int x = 8; x < 16; x++) assertEquals(0, alpha(img, paint, x, y), "back of the plane is clear");
        }
    }

    @Test
    void southernParkaIsABodyWithSleevesBracersAndFurTrim() throws Exception {
        JsonObject st = style("southern_parka");
        java.util.Set<String> parts = new java.util.HashSet<>();
        for (JsonElement el : st.getAsJsonArray("boxes")) {
            JsonObject b = el.getAsJsonObject();
            parts.add(b.get("part").getAsString());
            assertTrue(b.get("inflate").getAsFloat() <= 1.0f, b.get("name").getAsString() + " inflate");
        }
        assertEquals(java.util.Set.of("body", "right_arm", "left_arm"), parts, "chest garment parts");
        // thick collar ring: front/back 10 wide, 6 deep overall, at the neck
        JsonObject cf = box(st, "collar_f");
        JsonObject cb = box(st, "collar_b");
        assertEquals(10f, f(cf, "size", 0));
        assertEquals(10f, f(cb, "size", 0));
        assertEquals(6f, f(cb, "origin", 2) + f(cb, "size", 2) - f(cf, "origin", 2), "collar is 6 deep");
        assertTrue(f(cf, "origin", 1) <= 0f, "collar at the top of the body");
        // fur hem and cuffs at the bottom of the body and the top of each bracer
        assertEquals(12f, f(box(st, "hem"), "origin", 1) + f(box(st, "hem"), "size", 1), "hem along the bottom edge");
        for (String n : new String[] {"cuff_r", "cuff_l"}) {
            assertEquals(f(box(st, "bracer_" + n.substring(5)), "origin", 1) - 1f, f(box(st, n), "origin", 1), n + " sits on the bracer's top edge");
        }
        // colours: white-ish fur, blue body, grey bracer, brown belt
        BufferedImage img = ImageIO.read(WaterHeadgearGeometryTest.class.getResourceAsStream(
                SculptedArmor.garmentTexture("southern_parka", "avatarbending:southern_warrior").replace("avatarbending:", "/assets/avatarbending/")));
        assertEquals(64, img.getWidth());
        JsonObject torso = box(st, "torso");
        int tu = torso.getAsJsonArray("uv").get(0).getAsInt() + 4, tv = torso.getAsJsonArray("uv").get(1).getAsInt() + 4;
        int blue = img.getRGB(tu + 1, tv + 2);
        assertTrue((blue & 0xFF) > 130 && ((blue >> 16) & 0xFF) < 110, "blue parka");
        int belt = img.getRGB(tu + 1, tv + 8);
        assertTrue(((belt >> 16) & 0xFF) > (belt & 0xFF) + 20, "brown belt");
        JsonObject hem = box(st, "hem");
        int fur = 0;
        for (int y = 0; y < 2; y++) {
            for (int x = 0; x < 8; x++) {
                int rgb = img.getRGB(hem.getAsJsonArray("uv").get(0).getAsInt() + 4 + x, hem.getAsJsonArray("uv").get(1).getAsInt() + 4 + y);
                if ((rgb & 0xFF) > 150 && ((rgb >> 8) & 0xFF) > 150) fur++;
            }
        }
        assertTrue(fur >= 10, "fur hem is mostly white/cream: " + fur);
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
