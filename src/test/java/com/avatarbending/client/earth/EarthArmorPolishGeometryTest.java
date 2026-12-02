package com.avatarbending.client.earth;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

/** The final earth armor polish styles (Omashu sash, Royal Guard helm and tabard, Metal Clan cap and
 *  cable spool): geometry in the generated JSON, textures of the right size, in-bounds UVs, open faces. */
class EarthArmorPolishGeometryTest {
    private static final String ASSETS = "/assets/avatarbending/";

    private static JsonObject root() throws Exception {
        try (InputStream in = EarthArmorPolishGeometryTest.class.getResourceAsStream(ASSETS + "headgear/earth_headgear.json")) {
            assertNotNull(in, "missing earth_headgear.json");
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject styles() throws Exception {
        return root().getAsJsonObject("styles");
    }

    /** The boxes of a style: the old headgear styles are a plain array, the garments an object. */
    private static JsonArray boxesOf(JsonObject styles, String style) {
        var e = styles.get(style);
        assertNotNull(e, "no geometry for " + style);
        return e.isJsonArray() ? e.getAsJsonArray() : e.getAsJsonObject().getAsJsonArray("boxes");
    }

    private static BufferedImage texture(String dir, String style, String material) throws Exception {
        String path = ASSETS + "textures/models/armor/" + dir + "/" + style + "_" + material + ".png";
        try (InputStream in = EarthArmorPolishGeometryTest.class.getResourceAsStream(path)) {
            assertNotNull(in, "missing texture " + path);
            return ImageIO.read(in);
        }
    }

    private static JsonObject box(JsonObject style, String name) {
        for (var e : style.getAsJsonArray("boxes")) {
            if (e.getAsJsonObject().get("name").getAsString().equals(name)) return e.getAsJsonObject();
        }
        return fail("no box " + name);
    }

    private static void checkStyle(String style, String dir, String material) throws Exception {
        JsonObject all = styles();
        var def = all.get(style);
        assertNotNull(def, "no geometry for " + style);
        JsonArray size = def.isJsonArray() ? root().getAsJsonArray("texture_size") : def.getAsJsonObject().getAsJsonArray("texture_size");
        int tw = size.get(0).getAsInt();
        int th = size.get(1).getAsInt();
        BufferedImage img = texture(dir, style, material);
        assertEquals(tw, img.getWidth(), style + " width");
        assertEquals(th, img.getHeight(), style + " height");
        for (var e : boxesOf(all, style)) {
            JsonObject b = e.getAsJsonObject();
            JsonArray uv = b.getAsJsonArray("uv");
            JsonArray sz = b.getAsJsonArray("size");
            int u = uv.get(0).getAsInt(), v = uv.get(1).getAsInt();
            int w = sz.get(0).getAsInt(), h = sz.get(1).getAsInt(), d = sz.get(2).getAsInt();
            String n = style + "/" + b.get("name").getAsString();
            assertTrue(u >= 0 && v >= 0 && u + 2 * d + 2 * w <= tw && v + d + h <= th, n + " uv out of bounds");
        }
    }

    @Test
    void newStylesHaveGeometryAndTextures() throws Exception {
        checkStyle("army_cuirass_omashu", "garments", "omashu_leaf_green");
        checkStyle("army_cuirass_royal", "garments", "royal_earthbender_guard");
        checkStyle("royal_guard_helm", "headgear", "royal_earthbender_guard");
        checkStyle("metal_clan_cap", "headgear", "metal_clan");
        checkStyle("metal_clan_greaves", "garments", "metal_clan");
        checkStyle("conical_helmet", "headgear", "omashu_leaf_green");
    }

    @Test
    void omashuHasASashAndTheRoyalGuardATabardFrontAndBack() throws Exception {
        assertNotNull(box(styles().getAsJsonObject("army_cuirass_omashu"), "sash"));
        JsonObject royal = styles().getAsJsonObject("army_cuirass_royal");
        assertTrue(box(royal, "tabard_f").getAsJsonArray("origin").get(2).getAsFloat() < -3.2f, "tabard hangs in front of the cuirass");
        assertTrue(box(royal, "tabard_b").getAsJsonArray("origin").get(2).getAsFloat() > 3.0f, "tabard hangs behind the cuirass");
        assertTrue(box(royal, "tabard_f").getAsJsonArray("size").get(1).getAsInt() >= 12, "the tabard reaches over the hips");
    }

    @Test
    void royalHelmIsTallerAndWiderThanTheCommonOne() throws Exception {
        JsonObject royal = styles().getAsJsonObject("royal_guard_helm");
        double top = 0;
        for (var e : royal.getAsJsonArray("boxes")) {
            top = Math.min(top, e.getAsJsonObject().getAsJsonArray("origin").get(1).getAsFloat());
        }
        double commonTop = -19;                                    // the conical army helmet's tip
        assertTrue(top < commonTop - 3, "the royal crest towers over the common cone: " + top);
        assertTrue(box(royal, "brim").getAsJsonArray("size").get(0).getAsInt() >= 18, "wider brim than the common 14");
    }

    @Test
    void facesStayOpenBelowTheBrow() throws Exception {
        JsonObject styles = styles();
        record Case(String style, String material, String box) {}
        for (Case c : new Case[] {new Case("conical_helmet", "earth_army_bender", "shell"),
                new Case("royal_guard_helm", "royal_earthbender_guard", "cap"),
                new Case("metal_clan_cap", "metal_clan", "cap")}) {
            JsonObject b = null;
            for (var e : (c.style.equals("conical_helmet") ? styles.getAsJsonArray(c.style) : styles.getAsJsonObject(c.style).getAsJsonArray("boxes"))) {
                if (e.getAsJsonObject().get("name").getAsString().equals(c.box)) b = e.getAsJsonObject();
            }
            assertNotNull(b, c.style);
            String dir = "headgear";
            BufferedImage img = texture(dir, c.style, c.material);
            int u = b.getAsJsonArray("uv").get(0).getAsInt(), v = b.getAsJsonArray("uv").get(1).getAsInt();
            // front face of an 8x8x8 box: x = u + 8, y = v + 8; rows 3..7 (below the brow) must be clear
            for (int y = 3; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    int alpha = img.getRGB(u + 8 + x, v + 8 + y) >>> 24;
                    assertEquals(0, alpha, c.style + " face must be open at row " + y);
                }
            }
        }
    }
}
