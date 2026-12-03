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
            "fire_army_heavy_helmet", "fire_army_heavy",
            "fire_army_light_helmet", "fire_army_light",
            "yuyan_headband", "yuyan_archer");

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
    void imperialHelmetHasExactlyThreeTaperedSpikes() throws Exception {
        java.util.Map<String, Float> tops = new java.util.TreeMap<>();
        java.util.Map<String, Integer> counts = new java.util.TreeMap<>();
        for (JsonElement el : imperial().getAsJsonArray("boxes")) {
            JsonObject b = el.getAsJsonObject();
            String n = b.get("name").getAsString();
            float top = b.getAsJsonArray("origin").get(1).getAsFloat() - b.get("inflate").getAsFloat();
            if (n.startsWith("spike_")) {
                String spike = n.substring(0, n.length() - 1);   // spike_c, spike_l, spike_r
                tops.merge(spike, top, Math::min);
                counts.merge(spike, 1, Integer::sum);
            } else {
                assertTrue(top > -9f, "only spikes may rise above the dome, got " + n + " at " + top);
            }
        }
        assertEquals(3, tops.size(), "three spikes: " + tops);
        for (var e : counts.entrySet()) assertTrue(e.getValue() >= 3, e.getKey() + " is a stacked taper");
        assertTrue(tops.get("spike_c") < tops.get("spike_l") && tops.get("spike_c") < tops.get("spike_r"), "centre tallest");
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

    @Test
    void fireSageHeadpieceIsOneFlamePlateOnAGoldBand() throws Exception {
        JsonObject sage;
        try (InputStream in = getClass().getResourceAsStream("/assets/avatarbending/headgear/fire_headgear.json")) {
            sage = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("styles").getAsJsonObject("fire_sage_headpiece");
        }
        JsonObject plate = null;
        int plates = 0, band = 0;
        for (JsonElement el : sage.getAsJsonArray("boxes")) {
            JsonObject b = el.getAsJsonObject();
            String n = b.get("name").getAsString();
            if (n.equals("plate")) { plate = b; plates++; }
            if (n.equals("band")) band++;
            assertTrue(!n.matches("p[0-9]|f1|tip"), "no stacked layer-cake plates: " + n);
        }
        assertEquals(1, plates, "exactly one plate");
        assertEquals(1, band, "gold head band kept");
        assertTrue(plate.getAsJsonArray("size").get(1).getAsFloat() >= 12f, "tall plate");
        assertTrue(plate.getAsJsonArray("size").get(2).getAsFloat() <= 2f, "front face 1-2 px thick");
        int u = plate.getAsJsonArray("uv").get(0).getAsInt();
        int v = plate.getAsJsonArray("uv").get(1).getAsInt();
        int w = (int) plate.getAsJsonArray("size").get(0).getAsFloat();
        int h = (int) plate.getAsJsonArray("size").get(1).getAsFloat();
        int d = (int) plate.getAsJsonArray("size").get(2).getAsFloat();
        BufferedImage img;
        try (InputStream in = getClass().getResourceAsStream(
                "/assets/avatarbending/textures/models/armor/headgear/fire_sage_headpiece_fire_sage.png")) {
            img = ImageIO.read(in);
        }
        int fx = u + d, fy = v + d;
        int[] widths = new int[h];
        int maxW = 0, widestRow = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) if ((img.getRGB(fx + x, fy + y) >>> 24) != 0) widths[y]++;
            if (widths[y] > maxW) { maxW = widths[y]; widestRow = y; }
        }
        assertEquals(2, widths[0], "2x2 tip block at the top");
        assertEquals(2, widths[1], "2x2 tip block at the top");
        assertTrue(maxW >= 10 && maxW <= 11, "widest about 10 px: " + maxW);
        assertTrue(widestRow > 3 && widestRow < h - 3, "widest in the middle");
        assertTrue(widths[h - 1] <= 4, "narrow at the head band");
        for (int y = 1; y <= widestRow; y++) assertTrue(widths[y] >= widths[y - 1], "widens upward-to-middle");
        // gold rim on the outline, red inside, and no full-width gold stripe across the plate
        int mid = w / 2;
        assertTrue(isGold(img.getRGB(fx + mid, fy)) && isGold(img.getRGB(fx + mid, fy + 1)), "gold tip");
        int goldInside = 0;
        for (int y = 0; y < h; y++) {
            int gold = 0;
            for (int x = 0; x < w; x++) if (isGold(img.getRGB(fx + x, fy + y))) gold++;
            assertTrue(gold < widths[y] || widths[y] <= 4, "no gold stripe across row " + y);
            if (y >= 5 && y <= 11) goldInside += gold;
        }
        assertTrue(goldInside >= 20, "gold flame emblem plus rim in the middle rows");
        assertTrue(isRed(img.getRGB(fx + mid + 2, fy + 6)), "red fill beside the emblem");
    }

    private static java.util.Map<String, JsonObject> boxes(String style) throws Exception {
        try (InputStream in = FireHeadgearGeometryTest.class.getResourceAsStream("/assets/avatarbending/headgear/fire_headgear.json")) {
            JsonObject st = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()
                    .getAsJsonObject("styles").getAsJsonObject(style);
            java.util.Map<String, JsonObject> out = new java.util.LinkedHashMap<>();
            for (JsonElement el : st.getAsJsonArray("boxes")) out.put(el.getAsJsonObject().get("name").getAsString(), el.getAsJsonObject());
            return out;
        }
    }

    private static float f(JsonObject b, String key, int i) {
        return b.getAsJsonArray(key).get(i).getAsFloat();
    }

    @Test
    void fireArmyLightHelmetIsADomeWithCrestFlaredFlapsAndWideNeckGuard() throws Exception {
        var boxes = boxes("fire_army_light_helmet");
        assertTrue(!boxes.containsKey("face") && !boxes.containsKey("mask"), "no faceplate (open face)");
        for (var e : boxes.entrySet()) {
            JsonObject b = e.getValue();
            if (b.has("rotation")) continue;   // rotated boxes: checked by their pivots below
            float frontZ = f(b, "origin", 2) - b.get("inflate").getAsFloat();
            float bottom = f(b, "origin", 1) + f(b, "size", 1) + b.get("inflate").getAsFloat();
            if (frontZ < -4f) assertTrue(bottom <= -3.5f, e.getKey() + " must not cover the eyes and mouth");
        }
        // dome: 3+ tiers, each narrower than the one below, each higher
        float prevWidth = 99, prevTop = 99;
        for (String t : new String[] {"tier0", "tier1", "tier2", "tier3"}) {
            JsonObject b = boxes.get(t);
            float w = f(b, "size", 0) + 2 * b.get("inflate").getAsFloat();
            float top = f(b, "origin", 1) - b.get("inflate").getAsFloat();
            assertTrue(w < prevWidth, t + " narrower than the tier below");
            assertTrue(top < prevTop, t + " higher than the tier below");
            prevWidth = w;
            prevTop = top;
        }
        assertTrue(prevWidth <= 4f, "the dome ends in a small top");
        // crest: runs front to back, its front piece reaches past the dome front and is tilted
        JsonObject rf = boxes.get("ridge_f");
        assertTrue(rf.has("rotation") && f(rf, "origin", 2) < f(boxes.get("tier1"), "origin", 2) - 0.4f, "crest ends in a point at the front");
        assertTrue(boxes.get("ridge_b").has("rotation") && boxes.containsKey("ridge_m"), "crest runs over the dome to the back");
        // side flaps flare outward (rotated away from the head), neck guard is wide and angled back
        assertTrue(f(boxes.get("fr2"), "rotation", 2) > 0 && f(boxes.get("fl2"), "rotation", 2) < 0, "flaps flare outward");
        assertTrue(f(boxes.get("fr2"), "origin", 1) + f(boxes.get("fr2"), "size", 1) >= -0.5f, "flaps hang to the jaw");
        assertTrue(f(boxes.get("neck3"), "size", 0) >= 16f && f(boxes.get("neck3"), "rotation", 0) > 0, "neck guard is wide and flares back");
        assertTrue(f(boxes.get("neck2"), "size", 0) > f(boxes.get("neck1"), "size", 0), "neck guard flares");
        assertTrue(!boxes("fire_army_heavy_helmet").containsKey("ridge_f"), "differs from the heavy helmet");
    }

    @Test
    void yuyanHeadbandIsAThinBandWithAForeheadTriangleAndTopKnot() throws Exception {
        var boxes = boxes("yuyan_headband");
        JsonObject band = boxes.get("band"), tri = boxes.get("tri"), knot = boxes.get("knot");
        assertTrue(band != null && tri != null && knot != null, "band, triangle, knot");
        assertTrue(f(band, "size", 1) <= 2f, "thin band");
        for (var e : boxes.entrySet()) {
            if (f(e.getValue(), "origin", 2) < 0 && !e.getKey().equals("knot")) assertTrue(f(e.getValue(), "origin", 1) + f(e.getValue(), "size", 1) < -3f, e.getKey() + " stays on the forehead");
        }
        JsonObject hair = boxes.get("hair");
        assertTrue(hair != null, "dark hair shell over the crown");
        assertTrue(hair.get("inflate").getAsFloat() > band.get("inflate").getAsFloat(), "hair sits outside the band");
        assertTrue(f(hair, "origin", 1) <= f(band, "origin", 1) - 1f, "hair covers the crown above the band");
        assertTrue(f(tri, "origin", 2) < f(band, "origin", 2) - band.get("inflate").getAsFloat() + 0.01f, "triangle sits proud of the band");
        assertTrue(f(tri, "size", 2) <= 1f && f(tri, "size", 0) <= 5f, "small plate");
        assertTrue(f(knot, "origin", 1) < -8f, "top-knot rises above the head");
        BufferedImage img;
        try (InputStream in = getClass().getResourceAsStream(
                "/assets/avatarbending/textures/models/armor/headgear/yuyan_headband_yuyan_archer.png")) {
            img = ImageIO.read(in);
        }
        int fx = tri.getAsJsonArray("uv").get(0).getAsInt() + 1, fy = tri.getAsJsonArray("uv").get(1).getAsInt() + 1;
        assertEquals(255, img.getRGB(fx + 2, fy) >>> 24, "apex pixel");
        assertEquals(0, img.getRGB(fx, fy) >>> 24, "triangle outline cut out at the corner");
        assertEquals(255, img.getRGB(fx, fy + 2) >>> 24, "full base row");
    }

    private static boolean isGold(int argb) {
        return (argb >>> 24) != 0 && (argb >> 16 & 255) > 180 && (argb >> 8 & 255) > 140 && (argb & 255) < 120;
    }

    private static boolean isRed(int argb) {
        return (argb >>> 24) != 0 && (argb >> 16 & 255) > 120 && (argb >> 8 & 255) < 70;
    }
}
