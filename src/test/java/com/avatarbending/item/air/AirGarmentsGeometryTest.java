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
        assertEquals(4, checked, "young shawl, monk robe, nun robe, anointing robe");
        assertEquals(8, styles.size(), "four chest styles, three leg styles, the anointing hood");
        assertEquals("anointing_hood", AirClothing.headStyle(AirClothing.Garment.ANOINTING_ROBE));
        assertTrue(styles.has("anointing_hood"));
        assertTrue(styles.getAsJsonObject("monk_robe").getAsJsonArray("boxes").size() >= 5, "torso, sash, two sleeves, pendant");
    }

    @Test
    void robesHaveNarrowSleevesWoodenPendantAndUCord() throws Exception {
        JsonObject root;
        try (InputStream in = getClass().getResourceAsStream(ASSETS + "headgear/air_garments.json")) {
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (String style : new String[]{"monk_robe", "nun_robe"}) {
            JsonObject pendant = null;
            for (var e : root.getAsJsonObject("styles").getAsJsonObject(style).getAsJsonArray("boxes")) {
                JsonObject b = e.getAsJsonObject();
                String n = b.get("name").getAsString();
                if (n.startsWith("sleeve")) assertTrue(b.get("inflate").getAsFloat() <= 0.2f, style + " " + n + " sleeve too wide");
                assertFalse(n.startsWith("bead"), style + ": the cord is painted flat, no 3D beads");
                if (n.equals("pendant")) pendant = b;
            }
            assertNotNull(pendant, style + " pendant");
            assertEquals(7, (int) pendant.getAsJsonArray("size").get(0).getAsFloat(), "7x7 medallion");
            assertEquals(7, (int) pendant.getAsJsonArray("size").get(1).getAsFloat());
            assertEquals(1, (int) pendant.getAsJsonArray("size").get(2).getAsFloat());
            assertTrue(pendant.getAsJsonArray("origin").get(1).getAsFloat() >= 0.5f, "disc hangs on the chest, below the collar");
            BufferedImage img;
            try (InputStream in = getClass().getResourceAsStream(ASSETS + "textures/models/armor/garments/" + style + ".png")) {
                img = ImageIO.read(in);
            }
            // pendant front face: uv (8,44), 7x7x1 -> front at x 9..15, y 45..51; corners clear, cream spiral on dark wood
            int px = pendant.getAsJsonArray("uv").get(0).getAsInt() + 1;
            int py = pendant.getAsJsonArray("uv").get(1).getAsInt() + 1;
            assertEquals(0, img.getRGB(px, py) >>> 24, style + " disc corner clear (round)");
            assertEquals(0, img.getRGB(px + 6, py + 6) >>> 24, style + " disc corner clear (round)");
            int dark = 0, light = 0;
            for (int y = 0; y < 7; y++) for (int x = 0; x < 7; x++) {
                if (img.getRGB(px + x, py + y) >>> 24 == 0) continue;
                boolean isDark = lum(img.getRGB(px + x, py + y)) < 120;
                if (isDark) dark++; else light++;
            }
            assertTrue(dark >= 14 && light >= 12, style + " disc: cream spiral on a dark wood face, dark=" + dark + " light=" + light);
            // the spiral starts at the centre and leaves tan between its turns
            assertTrue(lum(img.getRGB(px + 3, py + 3)) < lum(img.getRGB(px + 2, py + 3)) - 40, style + " swirl centre dark, cream turn beside it");
            assertTrue(lum(img.getRGB(px + 1, py + 1)) > lum(img.getRGB(px + 2, py + 1)) + 40, style + " cream turn between dark gaps");
            // transparent pixels around the disc carry tan, not black, so mip-mapping cannot darken the edge
            assertEquals(0, img.getRGB(px + 7, py) >>> 24, style + " pendant side faces clear");
            assertTrue(lum(img.getRGB(px + 7, py)) > 100, style + " clear texels are tan, not black");
            // cord pixels painted on the torso front: collar sides (monk) or strands below the mantle (nun)
            // painted 1 px cord: monk at the collar (x 5 and 10, row 4), nun at the torso edge below the mantle (x 4 and 11, row 7)
            boolean nun = style.equals("nun_robe");
            int cordRow = nun ? 7 : 4;
            int cordL = nun ? 4 : 5;
            int cordR = nun ? 11 : 10;
            assertTrue(lum(img.getRGB(cordL, cordRow)) < lum(img.getRGB(cordL + 1, cordRow)) - 5, style + " cord left");
            assertTrue(lum(img.getRGB(cordR, cordRow)) < lum(img.getRGB(cordR - 1, cordRow)) - 5, style + " cord right");
        }
    }

    @Test
    void leggingsAreFlaredRobeSkirtsWithDarkHem() throws Exception {
        JsonObject root;
        try (InputStream in = getClass().getResourceAsStream(ASSETS + "headgear/air_garments.json")) {
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        for (AirClothing.Garment g : new AirClothing.Garment[]{AirClothing.Garment.YOUNG_GARB,
                AirClothing.Garment.MONK_ROBES, AirClothing.Garment.NUN_ROBES}) {
            String style = AirClothing.legsStyle(g);
            assertNotNull(style, g + " legs style");
            JsonObject s = root.getAsJsonObject("styles").getAsJsonObject(style);
            int legBoxes = 0, hems = 0;
            float maxInflate = 0f, bottom = 0f;
            for (var e : s.getAsJsonArray("boxes")) {
                JsonObject b = e.getAsJsonObject();
                String part = b.get("part").getAsString();
                assertTrue(part.equals("body") || part.equals("right_leg") || part.equals("left_leg"), style + " part " + part);
                if (part.endsWith("_leg")) {
                    legBoxes++;
                    float inf = b.get("inflate").getAsFloat();
                    maxInflate = Math.max(maxInflate, inf);
                    bottom = Math.max(bottom, b.getAsJsonArray("origin").get(1).getAsFloat()
                            + b.getAsJsonArray("size").get(1).getAsFloat());
                    if (b.get("name").getAsString().startsWith("hem")) hems++;
                }
            }
            assertEquals(6, legBoxes, style + ": upper, lower, hem per leg");
            assertEquals(2, hems, style + " hem per leg");
            if (g == AirClothing.Garment.YOUNG_GARB) {
                // loose gathered trousers: some volume, but the cuff is narrower than the baggy lower leg (not a flare)
                float cuffInflate = 9f;
                for (var e : s.getAsJsonArray("boxes")) {
                    JsonObject b = e.getAsJsonObject();
                    if (b.get("name").getAsString().startsWith("hem")) cuffInflate = Math.min(cuffInflate, b.get("inflate").getAsFloat());
                }
                assertTrue(maxInflate >= 0.7f && maxInflate < 1.0f, style + " baggy but not a flared skirt");
                assertTrue(cuffInflate < maxInflate - 0.2f, style + " cuff gathered tighter than the lower leg");
            } else {
                assertTrue(maxInflate >= 1.0f, style + " flares out past the leg");
            }
            assertTrue(bottom <= 10.5f && bottom >= 9f, style + " ends just above the ankle");
            assertNotNull(AirClothing.chestStyle(g));
            BufferedImage img;
            try (InputStream in = getClass().getResourceAsStream(ASSETS + "textures/models/armor/garments/" + style + ".png")) {
                assertNotNull(in, style + " texture");
                img = ImageIO.read(in);
            }
            // hem box uv (0,9) 4x1x4: front at x 4..8, y 13; upper box front at x 28..32, y 4..9
            assertTrue(lum(img.getRGB(5, 13)) < lum(img.getRGB(29, 6)) - 15, style + " hem darker than the skirt");
            // vertical fold shading: neighbouring columns of the lower box front (x 44..48, y 4..8) differ
            assertTrue(Math.abs(lum(img.getRGB(44, 5)) - lum(img.getRGB(46, 5))) >= 8, style + " fold shading");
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

    @Test
    void anointingHoodIsASoftVoxelClothHoodWithAFaceOpeningAndAShoulderCowl() throws Exception {
        JsonObject root;
        try (InputStream in = getClass().getResourceAsStream(ASSETS + "headgear/air_garments.json")) {
            root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        JsonObject style = root.getAsJsonObject("styles").getAsJsonObject("anointing_hood");
        JsonArray boxes = style.getAsJsonArray("boxes");
        assertTrue(boxes.size() >= 100 && boxes.size() <= 320, "voxel sculpt box count " + boxes.size());
        float top = 99, cowlHalfWidth = 0;
        for (var e : boxes) {
            JsonObject b = e.getAsJsonObject();
            assertEquals("head", b.get("part").getAsString(), "a head item only renders head parts");
            assertTrue(!b.has("rotation"), "pure voxel boxes");
            float x0 = b.getAsJsonArray("origin").get(0).getAsFloat(), y0 = b.getAsJsonArray("origin").get(1).getAsFloat();
            float z0 = b.getAsJsonArray("origin").get(2).getAsFloat();
            float sx = b.getAsJsonArray("size").get(0).getAsFloat(), sz = b.getAsJsonArray("size").get(2).getAsFloat();
            float sy = b.getAsJsonArray("size").get(1).getAsFloat();
            top = Math.min(top, y0);
            if (y0 + sy > -0.5f && y0 > -3f) cowlHalfWidth = Math.max(cowlHalfWidth, Math.max(Math.abs(x0), Math.abs(x0 + sx)));
            // the face stays open: nothing in front of the head face between the cheeks above the chin
            boolean inFront = z0 < -4.2f && y0 < 0f && y0 + sy > -8f && x0 + sx > -3.5f && x0 < 3.5f;
            assertTrue(!inFront, "face opening must stay clear: " + b.get("name").getAsString());
        }
        assertTrue(top <= -9.5f && top >= -11.5f, "rounded top a little above the head: " + top);
        assertTrue(cowlHalfWidth >= 7.5f && cowlHalfWidth <= 8.5f, "cowl up to 16 px wide at the bottom: " + cowlHalfWidth * 2);
        BufferedImage img;
        try (InputStream in = getClass().getResourceAsStream(ASSETS + "textures/models/armor/garments/anointing_hood.png")) {
            img = ImageIO.read(in);
        }
        assertEquals(style.getAsJsonArray("texture_size").get(0).getAsInt(), img.getWidth());
        for (var e : boxes) {
            JsonArray uv = e.getAsJsonObject().getAsJsonArray("uv");
            assertEquals(255, img.getRGB(uv.get(0).getAsInt() + 1, uv.get(1).getAsInt() + 1) >>> 24, "every box sits on a solid swatch");
        }
        for (var e : root.getAsJsonObject("styles").getAsJsonObject("anointing_robe").getAsJsonArray("boxes")) {
            assertTrue(!e.getAsJsonObject().get("name").getAsString().startsWith("cowl"), "the cowl lives on the hood");
        }
    }
}
