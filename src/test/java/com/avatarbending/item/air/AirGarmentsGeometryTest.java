package com.avatarbending.item.air;

import com.avatarbending.core.air.AirClothing;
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

/** Every sculpted air garment style must exist, with a right-sized texture and in-bounds box UVs. */
class AirGarmentsGeometryTest {
    private static final String ASSETS = "/assets/avatarbending/";

    @Test
    void stylesTexturesAndUvsAreValid() throws Exception {
        JsonObject root;
        try (InputStream in = getClass().getResourceAsStream(ASSETS + "headgear/air_garments.json")) {
            assertNotNull(in, "missing air_garments.json");
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        JsonObject styles = root.getAsJsonObject("styles");
        int checked = 0;
        for (AirClothing.Garment g : AirClothing.Garment.values()) {
            {
                String style = AirClothing.chestStyle(g);
                if (style == null) continue;
                checked++;
                assertTrue(styles.has(style), "style missing: " + style);
                JsonObject s = styles.getAsJsonObject(style);
                int tw = s.getAsJsonArray("texture_size").get(0).getAsInt();
                int th = s.getAsJsonArray("texture_size").get(1).getAsInt();
                BufferedImage img;
                try (InputStream in = getClass().getResourceAsStream(ASSETS + "textures/models/armor/garments/" + style + ".png")) {
                    assertNotNull(in, "missing texture for " + style);
                    img = ImageIO.read(in);
                }
                assertEquals(tw, img.getWidth(), style + " width");
                assertEquals(th, img.getHeight(), style + " height");
                for (var e : s.getAsJsonArray("boxes")) {
                    JsonObject b = e.getAsJsonObject();
                    JsonArray uv = b.getAsJsonArray("uv");
                    JsonArray sz = b.getAsJsonArray("size");
                    int u = uv.get(0).getAsInt(), v = uv.get(1).getAsInt();
                    int w = sz.get(0).getAsInt(), h = sz.get(1).getAsInt(), d = sz.get(2).getAsInt();
                    String n = style + "/" + b.get("name").getAsString();
                    assertTrue(u >= 0 && v >= 0, n + " uv negative");
                    assertTrue(u + 2 * d + 2 * w <= tw, n + " uv exceeds width");
                    assertTrue(v + d + h <= th, n + " uv exceeds height");
                }
            }
        }
        assertEquals(3, checked, "young shawl, monk robe, nun robe");
        assertEquals(3, styles.size());
        assertTrue(styles.getAsJsonObject("monk_robe").getAsJsonArray("boxes").size() >= 12, "necklace boxes");
    }

    @Test
    void robesHaveNarrowSleevesWoodenPendantAndUCord() throws Exception {
        JsonObject root;
        try (InputStream in = getClass().getResourceAsStream(ASSETS + "headgear/air_garments.json")) {
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (String style : new String[]{"monk_robe", "nun_robe"}) {
            JsonObject pendant = null;
            int beads = 0;
            float lowestBead = -99, edgeBead = 0;
            for (var e : root.getAsJsonObject("styles").getAsJsonObject(style).getAsJsonArray("boxes")) {
                JsonObject b = e.getAsJsonObject();
                String n = b.get("name").getAsString();
                if (n.startsWith("sleeve")) assertTrue(b.get("inflate").getAsFloat() <= 0.2f, style + " " + n + " sleeve too wide");
                if (n.equals("pendant")) pendant = b;
                if (n.startsWith("bead_l")) {
                    beads++;
                    float y = b.getAsJsonArray("origin").get(1).getAsFloat();
                    lowestBead = Math.max(lowestBead, y);
                    if (n.equals("bead_l0")) edgeBead = y;
                }
            }
            assertNotNull(pendant, style + " pendant");
            assertEquals(3, (int) pendant.getAsJsonArray("size").get(0).getAsFloat());
            assertEquals(3, (int) pendant.getAsJsonArray("size").get(1).getAsFloat());
            assertEquals(1, (int) pendant.getAsJsonArray("size").get(2).getAsFloat());
            assertTrue(beads >= 4, "bead cord per side");
            assertTrue(lowestBead > edgeBead + 2f, "cord dips below its ends (U, not a V)");
        }
    }

    @Test
    void shadingAndCuffs() throws Exception {
        for (String style : new String[]{"monk_robe", "nun_robe"}) {
            BufferedImage img;
            try (InputStream in = getClass().getResourceAsStream(ASSETS + "textures/models/armor/garments/" + style + ".png")) {
                img = ImageIO.read(in);
            }
            // sleeve_r uv (0,16), 4x12x4: front face x 4..8, y 20..32
            assertTrue(lum(img.getRGB(5, 31)) < lum(img.getRGB(5, 25)), style + " cuff darker than sleeve");
            // torso front face x 4..12, y 4..16: centre lighter than the side column, hem darker
            assertTrue(lum(img.getRGB(7, 9)) > lum(img.getRGB(4, 9)), style + " centre lighter than sides");
            assertTrue(lum(img.getRGB(7, 15)) < lum(img.getRGB(7, 12)), style + " hem darker");
        }
    }

    private static int lum(int argb) {
        return ((argb >> 16 & 255) * 3 + (argb >> 8 & 255) * 6 + (argb & 255)) / 10;
    }
}
