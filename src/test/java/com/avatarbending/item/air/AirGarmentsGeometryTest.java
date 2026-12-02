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
}
